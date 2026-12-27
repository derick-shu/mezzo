"""Unit tests for the recognition service. They use fakes, so no model files are needed."""
import base64
import os
import unittest

import cv2
import numpy as np

import MainServer
from Tool import MultiRest, StaffLines


class FakeOCR:
    def __init__(self, words):
        self.words = words

    def RunTool(self, image):
        return [[None, (word, 0.99)] for word in self.words], None


class FakeDet:
    """Stands in for a YOLO detector: always returns the given boxes."""
    def __init__(self, boxes):
        self.boxes = boxes
        self.calls = 0

    def RunTool(self, image):
        self.calls += 1
        return self.boxes


def processor_with_ocr(words):
    p = MainServer.ImgProcess.__new__(MainServer.ImgProcess)
    p.OCR = FakeOCR(words)
    return p


class OcrTest(unittest.TestCase):
    def run_ocr(self, words):
        return processor_with_ocr(words).RunOcr(np.zeros((100, 200, 3), dtype=np.uint8))

    def test_tempo_and_bpm_in_one_token(self):
        self.assertEqual(("allegro", 96), self.run_ocr(["AllegroJ=96"]))

    def test_tempo_and_bpm_on_separate_lines(self):
        # The old code stopped at the first line and never saw the metronome number.
        self.assertEqual(("vivace", 132), self.run_ocr(["Study No. 6", "Vivace", "= 132"]))

    def test_full_width_colon_and_spaces(self):
        self.assertEqual(("", 56), self.run_ocr(["：56"]))
        self.assertEqual(("andante", 76), self.run_ocr(["Andante", "= 76"]))

    def test_longer_tempo_word_wins(self):
        self.assertEqual(("allegretto", None), self.run_ocr(["Allegrettomanontroppo"]))
        self.assertEqual(("prestissimo", None), self.run_ocr(["Prestissimo"]))

    def test_engraved_is_not_grave(self):
        self.assertEqual(("", None), self.run_ocr(["Engraved by LilyPond"]))

    def test_marcia_is_recognised(self):
        self.assertEqual(("marcia", None), self.run_ocr(["Tempo di Marcia"]))

    def test_out_of_range_numbers_are_ignored(self):
        self.assertEqual(("", None), self.run_ocr(["BWV 791 (A = 415 Hz)"]))
        self.assertEqual(("", None), self.run_ocr(["9:=35D"]))  # clef glyphs read as text


class ModelChoiceTest(unittest.TestCase):
    def test_parse_model(self):
        for v in ("single", "0", "Single-staff score", 0):
            self.assertTrue(MainServer.parse_model(v), v)
        for v in ("dual", "1", "Dual-staff score", "grand", 1):
            self.assertFalse(MainServer.parse_model(v), v)
        with self.assertRaises(ValueError):
            MainServer.parse_model("piano")

    def test_single_staff_uses_per_staff_detector_and_dual_uses_system_measures(self):
        p = MainServer.ImgProcess.__new__(MainServer.ImgProcess)
        p.OCR = FakeOCR([])
        p.single_staff = False
        p.cname = {2: '4-4'}
        p.JTDet = FakeDet([[10, 10, 50, 40, 0, 0.9], [10, 10, 90, 40, 2, 0.9]])  # one measure + one staff box
        p.DxpDet = FakeDet([[10, 10, 50, 40, 0, 0.9], [50, 10, 90, 40, 0, 0.9]])
        p.JPDet = FakeDet([])
        page = np.full((400, 300, 3), 255, np.uint8)
        res, _ = p.RunTool(page, single_staff=True)
        self.assertEqual((1, 0), (p.DxpDet.calls, p.JTDet.calls))
        self.assertEqual(2, sum(len(v) for v in res["beat"].values()))
        res, _ = p.RunTool(page, single_staff=False)
        self.assertEqual(1, p.JTDet.calls)
        self.assertEqual(1, sum(len(v) for v in res["beat"].values()))  # staff box (class 2) is not a measure


class RunJPTest(unittest.TestCase):
    def test_box_past_the_edge_does_not_drop_later_measures(self):
        p = MainServer.ImgProcess.__new__(MainServer.ImgProcess)
        p.cname = {2: '4-4'}
        p.JPDet = FakeDet([[0, 0, 5, 5, 2, 0.95]])
        img = np.full((100, 200), 255, np.uint8)
        rows = {1: [[-3, 10, 40, 60], [40, 10, 80, 60]], 2: [[0, 70, 0, 90], [10, 70, 60, 95]]}
        result, _ = p.RunJP(img, rows)
        self.assertEqual({1: {1: '4-4', 2: '4-4'}, 2: {1: '', 2: '4-4'}}, result)


    def test_warning_at_the_end_of_a_line_is_not_this_measures_meter(self):
        p = MainServer.ImgProcess.__new__(MainServer.ImgProcess)
        p.cname = {0: '3-4', 4: '6-8'}
        warning, own = [90, 0, 98, 40, 4, 0.99], [5, 0, 13, 40, 0, 0.8]
        self.assertEqual("", p.PickMeter([warning], 100))
        self.assertEqual("3-4", p.PickMeter([warning, own], 100))
        self.assertEqual("", p.PickMeter([], 100))


class MultiRestTest(unittest.TestCase):
    """A drawn staff: five lines 9 px apart from y=60, a box with the usual room, and what is put on it."""
    BOX = (20, 34, 300, 122)

    def staff(self):
        img = np.full((140, 320), 255, np.uint8)
        for k in range(5):
            cv2.line(img, (20, 60 + 9 * k), (300, 60 + 9 * k), 0, 1)
        return img

    def rest(self, text):
        img = self.staff()
        cv2.rectangle(img, (60, 75), (260, 81), 0, -1)
        (w, _), _ = cv2.getTextSize(text, cv2.FONT_HERSHEY_COMPLEX, 0.75, 2)
        cv2.putText(img, text, (160 - w // 2, 55), cv2.FONT_HERSHEY_COMPLEX, 0.75, 0, 2, cv2.LINE_AA)
        return img

    def test_the_number_above_a_thick_bar_is_the_number_of_measures(self):
        for number in (2, 4, 7, 12, 16):
            self.assertEqual(number, MultiRest.read_bars(self.rest(str(number)), self.BOX), number)

    def test_a_bar_without_a_number_is_one_measure(self):
        self.assertEqual(1, MultiRest.read_bars(self.rest(""), self.BOX))

    def test_a_number_without_a_bar_is_one_measure(self):
        img = self.staff()  # a rehearsal or measure number over an ordinary measure
        cv2.putText(img, "8", (152, 55), cv2.FONT_HERSHEY_COMPLEX, 0.75, 0, 2, cv2.LINE_AA)
        self.assertEqual(1, MultiRest.read_bars(img, self.BOX))

    def test_short_beams_in_a_row_are_not_a_rest_bar(self):
        img = self.rest("8")
        for x in range(90, 250, 40):
            img[70:86, x:x + 16] = 255
        self.assertEqual(1, MultiRest.read_bars(img, self.BOX))

    def test_a_box_past_the_page_edge_does_not_crash(self):
        self.assertEqual(1, MultiRest.read_bars(self.staff(), (-5, -9, 4, 3)))


class DropTextTest(unittest.TestCase):
    """A page with two measures, a title and a framed label. Boxes as the detector returns them."""
    MEASURES = [[20, 134, 160, 222, 0, 0.9], [160, 134, 300, 222, 0, 0.8]]
    TITLE, LABEL = [40, 10, 280, 98, 0, 0.88], [320, 94, 460, 182, 0, 0.7]

    def page(self):
        img = np.full((260, 480), 255, np.uint8)
        for k in range(5):
            cv2.line(img, (20, 160 + 9 * k), (300, 160 + 9 * k), 0, 1)
        cv2.putText(img, "Connexus", (45, 70), cv2.FONT_HERSHEY_COMPLEX, 1.4, 0, 3, cv2.LINE_AA)
        cv2.rectangle(img, (330, 120), (450, 156), 0, 1)
        cv2.putText(img, "Sm. Trgl.", (336, 145), cv2.FONT_HERSHEY_COMPLEX, 0.6, 0, 1, cv2.LINE_AA)
        return img

    def test_titles_and_framed_labels_are_not_measures(self):
        self.assertEqual(self.MEASURES, StaffLines.drop_text(self.page(), [self.TITLE, *self.MEASURES]))
        self.assertEqual(self.MEASURES, StaffLines.drop_text(self.page(), [*self.MEASURES, self.LABEL]))

    def test_a_box_the_detector_is_sure_about_stays(self):
        sure = [*self.TITLE[:5], 0.96]
        self.assertEqual([sure, *self.MEASURES], StaffLines.drop_text(self.page(), [sure, *self.MEASURES]))

    def test_a_faint_measure_next_to_another_one_stays(self):
        img = self.page()
        img[130:226, 162:300] = 255  # the staff lines of the second measure did not come out
        self.assertEqual(self.MEASURES, StaffLines.drop_text(img, self.MEASURES))

    def test_nothing_is_removed_when_most_of_the_page_fails(self):
        blank = np.full((260, 480), 255, np.uint8)
        self.assertEqual(self.MEASURES, StaffLines.drop_text(blank, self.MEASURES))
        self.assertEqual([], StaffLines.drop_text(blank, []))


class RoutesTest(unittest.TestCase):
    def setUp(self):
        class FakeJT:
            single_staff = False
            def RunTool(self, image, single_staff=None):
                self.seen = single_staff
                return {"velocity": "", "bpm": None, "beat": {}}, np.zeros((4, 4, 3), np.uint8)
        MainServer.JT = FakeJT()
        self.client = MainServer.server.test_client()
        ok, enc = cv2.imencode('.png', np.full((8, 8, 3), 255, np.uint8))
        self.image = base64.b64encode(enc.tobytes()).decode()

    def test_set_model(self):
        self.assertEqual({"Res": "ok"}, self.client.post("/SetModel", json={"Model": "single"}).get_json())
        self.assertTrue(MainServer.JT.single_staff)
        self.assertEqual({"Res": "ok"}, self.client.post("/SetModel", json={"Model": "Dual-staff score"}).get_json())
        self.assertFalse(MainServer.JT.single_staff)
        self.assertIn("msg", self.client.post("/SetModel", json={"Model": "piano"}).get_json())

    def test_run_image_takes_model_per_request(self):
        r = self.client.post("/RunImage", json={"page": 2, "Image": self.image, "Model": "single"}).get_json()
        self.assertEqual(2, r["page"])
        self.assertTrue(MainServer.JT.seen)
        self.client.post("/RunImage", json={"page": 1, "Image": self.image})
        self.assertIsNone(MainServer.JT.seen)  # falls back to the /SetModel default

    def test_unreadable_image_returns_error(self):
        r = self.client.post("/RunImage", json={"page": 1, "Image": base64.b64encode(b"nope").decode()}).get_json()
        self.assertIn("msg", r)

    def test_health(self):
        self.assertEqual({"status": "UP"}, self.client.get("/health").get_json())


@unittest.skipUnless(os.path.exists("model/SegDet.onnx") and os.path.exists("model/DxpDet.onnx"), "model files not downloaded")
class ModelSmokeTest(unittest.TestCase):
    """Runs the real models on a blank page: nothing should be detected and nothing should crash."""
    def test_blank_page(self):
        p = MainServer.ImgProcess()
        res, img = p.RunTool(np.full((1400, 1000, 3), 255, np.uint8), single_staff=False)
        self.assertEqual({}, res["beat"])


if __name__ == "__main__":
    unittest.main()
