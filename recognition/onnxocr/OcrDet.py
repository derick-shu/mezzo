import os
import sys
import cv2
from onnxocr.onnx_paddleocr import ONNXPaddleOcr

class OcrDets(object):
    def __init__(self,det_model="",rec_model=""):
        self.OCR=ONNXPaddleOcr(use_angle_cls=True, use_gpu=False)

    def RunTool(self,image):
        result = self.OCR.ocr(image)
        return result
