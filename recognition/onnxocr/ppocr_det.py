# Copyright (c) 2020 PaddlePaddle Authors. All Rights Reserved.
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
import os
import sys
import cv2
import numpy as np
import argparse
import onnxocr.ocrutils.operators
from onnxocr.ocrutils.db_postprocess import DBPostProcess, DetPostProcess

# add path
realpath = os.path.abspath(__file__)
_sep = os.path.sep
realpath = realpath.split(_sep)

DET_INPUT_SHAPE = [480, 480] # h,w

ONNX_PRE_PROCESS_CONFIG = [
        {
            'DetResizeForTest': 
            {
                'limit_side_len': 480,
                'limit_type': 'max',
            }
        }, 
        {
            'NormalizeImage': {
                'std': [0.229, 0.224, 0.225],
                'mean': [0.485, 0.456, 0.406],
                'scale': '1./255.',
                'order': 'hwc'
            }
        }, 
        ]

RKNN_PRE_PROCESS_CONFIG = [
        {
            'DetResizeForTest': {
                    'image_shape': DET_INPUT_SHAPE
                }
         }, 
        {
            'NormalizeImage': 
            {
                    'std': [1., 1., 1.],
                    'mean': [0., 0., 0.],
                    'scale': '1.',
                    'order': 'hwc'
            }
        }
        ]

POSTPROCESS_CONFIG = {
    'DBPostProcess':{
        'thresh': 0.3,
        'box_thresh': 0.6,
        'max_candidates': 1000,
        'unclip_ratio': 1.5,
        'use_dilation': False,
        'score_mode': 'fast',
    }
}

class TextDetector:
    def __init__(self, model_path) -> None:
        self.model, self.framework = setup_model(model_path)
        self.preprocess_funct = []
        PRE_PROCESS_CONFIG = ONNX_PRE_PROCESS_CONFIG if self.framework == 'onnx' else RKNN_PRE_PROCESS_CONFIG
        for item in PRE_PROCESS_CONFIG:
            for key in item:
                pclass = getattr(onnxocr.ocrutils.operators, key)
                p = pclass(**item[key])
                self.preprocess_funct.append(p)

        self.db_postprocess = DBPostProcess(**POSTPROCESS_CONFIG['DBPostProcess'])
        self.det_postprocess = DetPostProcess()

    def preprocess(self, img):
        for p in self.preprocess_funct:
            img = p(img)

        image_input = img['image']
        image_input = image_input.reshape(1, *image_input.shape)
        img['image'] = image_input
        
        return img

    def run(self, img):
        #print(img.shape)
        model_input = self.preprocess({'image':img})
        imgs=model_input['image']

        output = self.model.run([imgs])

        preds = {'maps' : output[0].astype(np.float32)}
        result = self.db_postprocess(preds, model_input['shape'])

        output = self.det_postprocess.filter_tag_det_res(result[0]['points'], img.shape)
        return output

def setup_model(model_path):

    if model_path.endswith('.rknn'):
        platform = 'rknn'
        from onnxocr.rknn_executor import RKNN_model_container
        model = RKNN_model_container(model_path)
    else:
        assert False, "{} is not rknn/onnx model".format(model_path)
    print('Model-{} is {} model, starting val'.format(model_path, platform))
    return model, platform
