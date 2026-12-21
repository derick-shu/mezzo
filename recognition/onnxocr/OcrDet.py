import os
import sys
import cv2
from onnxocr.onnx_paddleocr import ONNXPaddleOcr

class OcrDets(object):
    def __init__(self,det_model="",rec_model=""):
        # det_limit_side_len 1600 (default 960) keeps small text like metronome marks readable.
        self.OCR=ONNXPaddleOcr(use_angle_cls=True, use_gpu=False, det_limit_side_len=1600)

    def RunTool(self,image):
        result = self.OCR.ocr(image)
        return result
