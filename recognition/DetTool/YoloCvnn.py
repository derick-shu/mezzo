import argparse
from typing import Any, Dict, List
import cv2.dnn
import numpy as np

class YoloCvnnDet():
    def __init__(self,onnx_model='',imgsize=640):
        self.model=self.LoadModel(onnx_model)
        self.T=0.2
        self.N = 0.5
        self.imgsize=imgsize

    def LoadModel(self,onnx_model):
        # Load the ONNX model
        model: cv2.dnn.Net = cv2.dnn.readNetFromONNX(onnx_model)
        return model

    def SetImage(self,image):
        original_image: np.ndarray = image
        [height, width, _] = original_image.shape

        # Prepare a square image for inference
        length = max((height, width))
        image = np.zeros((length, length, 3), np.uint8)
        image[0:height, 0:width] = original_image

        # Calculate scale factor
        scale = length / self.imgsize

        # Preprocess the image and prepare blob for model
        blob = cv2.dnn.blobFromImage(image, scalefactor=1 / 255, size=(self.imgsize, self.imgsize), swapRB=True)

        return blob,scale,original_image

    def RunTool(self,image):
        blob,scale,original_image=self.SetImage(image)
        self.model.setInput(blob)

        # Perform inference
        outputs = self.model.forward()

        # Prepare output array
        outputs = np.array([cv2.transpose(outputs[0])])
        rows = outputs.shape[1]

        boxes = []
        scores = []
        class_ids = []

        # Iterate through output to collect bounding boxes, confidence scores, and class IDs
        for i in range(rows):
            classes_scores = outputs[0][i][4:]
            (minScore, maxScore, minClassLoc, (x, maxClassIndex)) = cv2.minMaxLoc(classes_scores)
            if maxScore >= 0.1:
                box = [
                    outputs[0][i][0] - (0.5 * outputs[0][i][2]),  # x center - width/2 = left x
                    outputs[0][i][1] - (0.5 * outputs[0][i][3]),  # y center - height/2 = top y
                    outputs[0][i][2],  # width
                    outputs[0][i][3],  # height
                ]
                boxes.append(box)
                scores.append(maxScore)
                class_ids.append(maxClassIndex)

        result_boxes = cv2.dnn.NMSBoxes(boxes, scores, self.T, self.N, 0.5)

        detections = []

        # Iterate through NMS results to draw bounding boxes and labels
        for i in range(len(result_boxes)):
            index = result_boxes[i]
            box = boxes[index]
            x1=round(box[0] * scale)
            y1=round(box[1] * scale)
            x2=round((box[0] + box[2]) * scale)
            y2=round((box[1] + box[3]) * scale)
            id=class_ids[index]
            s=scores[index]
            detections.append([x1,y1 ,x2 ,y2 ,id,s])
        return detections


if __name__ == "__main__":
    obj=YoloCvnnDet("../model/SegDet.onnx")
    img = cv2.imread("../image/1.jpg")
    res=obj.RunTool(img)
    for r in res:
        print(r)
        x1, y1, x2, y2 ,id,score= r[::]
        cv2.rectangle(img, (int(x1), int(y1)), (int(x2), int(y2)), (0,255,200), 2)
    cv2.imshow("1", img)
    cv2.waitKey(0)