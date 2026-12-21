import unittest
from types import SimpleNamespace

import numpy as np

import MainServer


class FakeOCR:
    def __init__(self, words):
        self.words = words

    def RunTool(self, image):
        return [[None, (word, 0.99)] for word in self.words], None


class RecognitionUploadContractTest(unittest.TestCase):
    def test_ocr_extracts_tempo_and_numeric_bpm_from_ocr_token(self):
        processor = MainServer.ImgProcess.__new__(MainServer.ImgProcess)
        processor.OCR = FakeOCR(["AllegroJ=96"])
        processor.sudo = ["allegro", "adagio"]

        result = processor.RunOcr(np.zeros((100, 200, 3), dtype=np.uint8))

        self.assertEqual(("allegro", 96), result)

    def test_dual_staff_model_label_enables_dual_detector(self):
        MainServer.JT = SimpleNamespace(IsDxp=False)
        client = MainServer.server.test_client()

        response = client.post("/SetModel", json={"Model": "Dual-staff score"})

        self.assertEqual({"Res": "ok"}, response.get_json())
        self.assertTrue(MainServer.JT.IsDxp)


if __name__ == "__main__":
    unittest.main()
