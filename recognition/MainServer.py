"""Mezzo recognition service.

Reads one sheet-music page and returns what a click track needs:
the tempo marking, an optional metronome number, and a grid of measures with the
time signature detected in each one ({line: {measure: "3-4" or ""}}). A multi-measure rest is one
measure in the grid; "rests" says how many measures it stands for ({line: {measure: 8}}).
"""
import base64
import re
import time

import cv2
import flask
import numpy as np
from flask import request

from DetTool import YoloCvnn
from onnxocr import OcrDet
from Tool import CvTool, Log, MultiRest, StaffLines

server = flask.Flask(__name__)

# Tempo words, longest first so "allegretto" is never read as "allegro".
TEMPO_WORDS = ['prestissimo', 'vivacissimo', 'allegrissimo', 'larghissimo', 'allegretto', 'adagietto', 'andantino',
               'larghetto', 'moderato', 'allegro', 'andante', 'presto', 'vivace', 'adagio', 'marcia', 'grave', 'lento', 'largo']
# Substring match: OCR often drops spaces ("allegrettomanontroppo"). "engraved" must not read as "grave".
TEMPO_RE = re.compile('|'.join('(?<!en)grave' if w == 'grave' else w for w in TEMPO_WORDS))
# A metronome mark is read by OCR as "= 132", "J=132", "|132" or "：132".
BPM_RE = re.compile(r'(?:=|\||:|：)\s*(\d{2,3})\b')

# A time signature centered further right than this share of its measure is a warning for the next line.
WARNING_ZONE = 0.66

SINGLE_STAFF = {'0', 'single', 'single-staff score'}
GRAND_STAFF = {'1', 'dual', 'dual-staff score', 'grand'}


def parse_model(value):
    """Map the backend's score type to the detector to use. Returns True for single-staff music."""
    v = str(value).strip().lower()
    if v in SINGLE_STAFF:
        return True
    if v in GRAND_STAFF:
        return False
    raise ValueError(f'unknown Model {value!r}: use "single" or "dual"')


class ImgProcess(object):
    def __init__(self):
        Log.WriteLog("ImgProcess")
        # SegDet: YOLOv8s trained on whole pages. Classes: 0 = measure across a whole system
        # (all staves), 1 = measure on one staff, 2 = staff. Grand-staff music uses class 0.
        self.JTDet = YoloCvnn.YoloCvnnDet("./model/SegDet.onnx", imgsize=960)
        # DxpDet: YOLOv8n with one class, a measure on a single-line staff. Used for solo parts.
        self.DxpDet = YoloCvnn.YoloCvnnDet("./model/DxpDet.onnx", imgsize=960)
        # JP: YOLOv8s that finds a time signature inside one measure crop.
        self.JPDet = YoloCvnn.YoloCvnnDet("./model/JP.onnx", imgsize=320)
        self.OCR = OcrDet.OcrDets(det_model="", rec_model="")
        self.JPDet.T = 0.5
        self.DxpDet.T = 0.5
        self.imgname = ""
        # Class number -> meter sent to the backend. Common time (C) clicks as 4/4 and cut time as 2/2.
        # Must match CLASSES in tools/training/make_meter_crops.py.
        self.cname = {0: '3-4', 1: '9-8', 2: '4-4', 3: '12-8', 4: '6-8', 5: '3-2', 6: '3-8', 7: '2-2', 8: '6-4', 9: '8-8',
                      10: '2-4', 11: '5-4', 12: '7-8', 13: '4-4', 14: '2-2'}
        # Default for callers that still use /SetModel; /RunImage can pass "Model" per request instead.
        self.single_staff = False

    def Imgool(self, image, crop=True, full=False):
        """Resize to 2048 px wide, pad, straighten, and (for single-staff music) crop to the page.

        Output is grayscale at about half that resolution (see CvTool.GetRectImage), or at all of it with full=True.
        """
        h, w, _ = image.shape
        s = 2048 / w
        r_img = cv2.resize(image, (2048, int(h * s)), interpolation=cv2.INTER_AREA)
        ning = np.zeros((r_img.shape[0] + 200, r_img.shape[1] + 200, 3), dtype="uint8")
        py = int((ning.shape[0] - r_img.shape[0]) / 2)
        px = int((ning.shape[1] - r_img.shape[1]) / 2)
        ning[py:py + r_img.shape[0], px:px + r_img.shape[1]] = r_img
        if crop:
            img, t = CvTool.GetRectImage(ning, 0, 0)
        else:
            img, t = CvTool.GetRotatedPage(ning, 0, 0, full)
        return img

    def RunOcr(self, image):
        """Read the tempo word and metronome number from the top half of the page.

        Every OCR line is checked: the tempo word and the "= 132" often come back as separate lines.
        """
        h, w, _ = image.shape
        result = self.OCR.RunTool(image[0:int(h / 2), 0:w])
        tempo, bpm = "", None
        for res in (result[0] or []):
            text = str(res[1][0]).lower()
            if not tempo:
                m = TEMPO_RE.search(text.replace(" ", ""))
                if m:
                    tempo = m.group(0)
            if bpm is None:
                m = BPM_RE.search(text.replace(" ", ""))
                if m and 10 <= int(m.group(1)) <= 300:
                    bpm = int(m.group(1))
            if tempo and bpm is not None:
                break
        return tempo, bpm

    def PickMeter(self, Res, width):
        """The most certain time signature that belongs to this measure, or "" if there is none.

        When the meter changes at a line break, scores print the new time signature twice: as a warning at
        the far right of the last measure, and again on the next line. The warning must not count here.
        """
        for x1, y1, x2, y2, id, score in Res:  # best first
            if (x1 + x2) / 2 <= WARNING_ZONE * width:
                return self.cname[int(id)]
        return ""

    def RunJP(self, Img, RectList):
        """Find the time signature (if any) in every measure. Every measure stays in the result,
        even if its crop is empty or the model fails on it, so the measure count is never cut short."""
        Result = {}
        DarwL = []
        H, W = Img.shape[:2]
        for k, v in RectList.items():
            JPL = {}
            for m, rect in enumerate(v, 1):
                JPL[m] = ""
                # Boxes can reach past the page edge (e.g. x1 = -3); a negative index would wrap around.
                x1, y1 = max(0, int(rect[0])), max(0, int(rect[1]))
                x2, y2 = min(W, int(rect[2])), min(H, int(rect[3]))
                if x2 - x1 < 2 or y2 - y1 < 2:
                    continue
                try:
                    Res = self.JPDet.RunTool(cv2.cvtColor(Img[y1:y2, x1:x2], cv2.COLOR_GRAY2BGR))
                except Exception as ex:
                    Log.WriteLog(f"RunJP line {k} measure {m}: {ex}")
                    continue
                DarwL.append([x1, y1, Res])
                JPL[m] = self.PickMeter(Res, x2 - x1)
            Result[k] = JPL
        return Result, DarwL

    def RunTool(self, image, single_staff=None):
        """Full pipeline for one page. single_staff=None uses the /SetModel default."""
        if single_staff is None:
            single_staff = self.single_staff
        tempo, bpm = self.RunOcr(image)
        # The page is straightened but not cropped: under uneven light the crop can cut off the edge of the music.
        img = self.Imgool(image, crop=False)
        bimg = cv2.cvtColor(img, cv2.COLOR_GRAY2BGR)
        if single_staff:
            Res = StaffLines.drop_text(img, self.DxpDet.RunTool(bimg))
        else:
            Res = [r for r in self.JTDet.RunTool(bimg) if int(r[4]) == 0]
        RectList = self.SortParagraph(Res)
        JpRes, DarwL = self.RunJP(img, RectList)
        rests = self.RunRests(image, img, RectList) if single_staff else {}
        detimg = self.Darw(bimg, Res, DarwL, tempo)
        for k, v in rests.items():
            for m, bars in v.items():
                x1, y1, x2, y2 = RectList[k][m - 1]
                self.PutText(detimg, f'x{bars}', int(x1) + 6, int(y2) - 6)
        Result = {"velocity": tempo, "bpm": bpm, "beat": JpRes, "rests": rests}
        Log.WriteLog("Result=" + str(Result))
        return Result, detimg

    def RunRests(self, image, Img, RectList):
        """{line: {measure: number of measures}} for every multi-measure rest. Single-staff music only."""
        page = []

        def sharp():  # the full-size page is only needed when there is a rest to read
            if not page:
                page.append(self.Imgool(image, crop=False, full=True))
            return page[0]

        found = {}
        for k, v in RectList.items():
            for m, rect in enumerate(v, 1):
                try:
                    bars = MultiRest.read_bars(Img, rect, sharp)
                except Exception as ex:  # an unreadable rest counts as one measure, it must not lose the page
                    Log.WriteLog(f"RunRests line {k} measure {m}: {ex}")
                    continue
                if bars > 1:
                    found.setdefault(k, {})[m] = bars
        return found

    def SaveImg(self, Img, RectList):
        """Debug helper: write the first measure of each line to disk (how JP training crops were made)."""
        try:
            for k, v in RectList.items():
                for i, rect in enumerate(v, 1):
                    x1, y1, x2, y2 = rect
                    imgn = self.imgname + "-" + str(k) + "-" + str(i) + '.jpg'
                    cv2.imwrite(imgn, Img[y1:y2, x1:x2])
                    break
        except Exception:
            print("SaveImg Err")

    def Darw(self, img, result, JPR, T):
        self.PutText(img, T, 10, 50)
        for r in result:
            x1, y1, x2, y2, id, score = r[::]
            cv2.rectangle(img, (int(x1), int(y1)), (int(x2), int(y2)), (0, 255, 0), 2)
        for jp in JPR:
            x, y, res = jp
            for r in res:
                x1, y1, x2, y2, id, s = r
                cv2.rectangle(img, (int(x1 + x), int(y1 + y)), (int(x2 + x), int(y2 + y)), (255, 255, 0), 2)
                self.PutText(img, self.cname[int(id)], int(x1 + x), int(y1 + y))
        return img

    def PutText(self, img, s, x1, y1):
        cv2.putText(img, str(s), (x1, y1), cv2.FONT_HERSHEY_SIMPLEX, 1, (155, 155, 0), 1, cv2.LINE_AA)

    def SortParagraph(self, result):
        """Order measure boxes for reading: top to bottom by line, then left to right.

        Only class 0 boxes are measures. A jump of more than 20 px in the top edge starts a new line.
        """
        pointlist = [[x1, y1, x2, y2] for x1, y1, x2, y2, id, score in result if id == 0]
        pl = sorted(pointlist, key=lambda point: point[1])
        plist = {}
        vlist = []
        oy = 0
        if len(pl) == 0:
            return plist
        lastp = pl[len(pl) - 1]
        for p in pl:
            x1, y1, x2, y2 = p
            if oy == 0:
                vlist.append([x1, y1, x2, y2])
            else:
                if y1 - oy > 20:
                    plist[len(plist) + 1] = sorted(vlist, key=lambda point: point[0])
                    vlist = [[x1, y1, x2, y2]]
                else:
                    vlist.append([x1, y1, x2, y2])
            if lastp == p:
                plist[len(plist) + 1] = sorted(vlist, key=lambda point: point[0])
            oy = y1
        return plist


def _run(image, page, single_staff):
    start = time.perf_counter()
    Result, detimg = JT.RunTool(image, single_staff)
    _, img_encode = cv2.imencode('.jpg', detimg)
    bimg = base64.b64encode(img_encode.tobytes()).decode()
    Log.WriteLog("Time:" + str(time.perf_counter() - start))
    return {"size": len(bimg), "Res": Result, "page": page, 'img': bimg}


@server.route('/SetModel', methods=['post'])
def SetModel():
    """Legacy: set the default score type for later /RunImage calls without a "Model" field."""
    try:
        JT.single_staff = parse_model(request.json.get('Model'))
        return {"Res": "ok"}
    except Exception as e:
        Log.WriteLog('err:' + str(e))
        return {'msg': 'err:' + str(e)}


@server.route('/RunImage', methods=['post'])
def RunImage():
    """Body: {"page": 1, "Image": <base64 jpg/png>, "Model": "single" | "dual" (optional)}."""
    try:
        image_byte = base64.b64decode(request.json.get('Image'))
        image_data = cv2.imdecode(np.frombuffer(image_byte, np.uint8), cv2.IMREAD_COLOR)
        if image_data is None:
            raise ValueError('Image is not a readable JPEG or PNG')
        model = request.json.get('Model')
        return _run(image_data, request.json.get('page'), None if model is None else parse_model(model))
    except Exception as e:
        Log.WriteLog('err:' + str(e))
        return {'msg': 'err:' + str(e)}


@server.route('/RunFile', methods=['post'])
def RunFile():
    """Testing only: run on a file path on this machine. Body: {"page", "FileName", "Model" (optional)}."""
    try:
        image = cv2.imread(request.json.get('FileName'))
        if image is None:
            raise ValueError('File not found or not an image')
        model = request.json.get('Model')
        return _run(image, request.json.get('page'), None if model is None else parse_model(model))
    except Exception as e:
        Log.WriteLog('err:' + str(e))
        return {'msg': 'err:' + str(e)}


@server.route('/health', methods=['get'])
def Health():
    return {"status": "UP"}


if __name__ == '__main__':
    Log.InitLog()
    Log.WriteLog("Start Server")
    JT = ImgProcess()
    server.config['JSON_AS_ASCII'] = False
    server.run('127.0.0.1', 6000)
