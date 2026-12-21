"""Run an Ultralytics YOLOv8 detector exported to ONNX (no PyTorch needed).

Uses ONNX Runtime when it is installed (about 2x faster on CPU than OpenCV DNN), otherwise OpenCV DNN.
"""
import cv2
import cv2.dnn
import numpy as np

try:
    import onnxruntime as ort
except ImportError:  # OpenCV DNN fallback
    ort = None


class YoloCvnnDet():
    def __init__(self, onnx_model='', imgsize=640):
        self.session = None
        self.model = None
        self.LoadModel(onnx_model)
        self.T = 0.2   # confidence threshold
        self.N = 0.5   # overlap (IoU) threshold for non-max suppression
        self.imgsize = imgsize

    def LoadModel(self, onnx_model):
        if ort is not None:
            self.session = ort.InferenceSession(onnx_model, providers=['CPUExecutionProvider'])
            self.input_name = self.session.get_inputs()[0].name
        else:
            self.model = cv2.dnn.readNetFromONNX(onnx_model)
        return self.session or self.model

    def SetImage(self, image):
        """Pad to a square (black, bottom/right) and build the network input blob."""
        [height, width, _] = image.shape
        length = max((height, width))
        square = np.zeros((length, length, 3), np.uint8)
        square[0:height, 0:width] = image
        scale = length / self.imgsize
        blob = cv2.dnn.blobFromImage(square, scalefactor=1 / 255, size=(self.imgsize, self.imgsize), swapRB=True)
        return blob, scale, image

    def Forward(self, blob):
        if self.session is not None:
            return self.session.run(None, {self.input_name: blob})[0]
        self.model.setInput(blob)
        return self.model.forward()

    def RunTool(self, image):
        """Detect objects. Returns [[x1, y1, x2, y2, class_id, score], ...] in image pixels, best first."""
        blob, scale, _ = self.SetImage(image)
        outputs = self.Forward(blob)        # shape (1, 4 + classes, candidates)
        rows = outputs[0].T                 # one row per candidate: cx, cy, w, h, class scores...
        class_scores = rows[:, 4:]
        best = class_scores.argmax(axis=1)
        best_score = class_scores[np.arange(len(rows)), best]
        keep = np.where(best_score >= 0.1)[0]

        boxes, scores, class_ids = [], [], []
        for i in keep:
            cx, cy, w, h = rows[i][:4]
            boxes.append([cx - (0.5 * w), cy - (0.5 * h), w, h])   # left, top, width, height
            scores.append(float(best_score[i]))
            class_ids.append(int(best[i]))

        detections = []
        for index in cv2.dnn.NMSBoxes(boxes, scores, self.T, self.N, 0.5):
            box = boxes[index]
            x1 = round(box[0] * scale)
            y1 = round(box[1] * scale)
            x2 = round((box[0] + box[2]) * scale)
            y2 = round((box[1] + box[3]) * scale)
            detections.append([x1, y1, x2, y2, class_ids[index], scores[index]])
        return detections


if __name__ == "__main__":
    import sys
    obj = YoloCvnnDet(sys.argv[1] if len(sys.argv) > 1 else "../model/SegDet.onnx", imgsize=960)
    img = cv2.imread(sys.argv[2] if len(sys.argv) > 2 else "../sample.jpg")
    for r in obj.RunTool(img):
        print(r)
