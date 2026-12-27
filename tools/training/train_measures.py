"""Train DxpDet, the single-staff measure detector, and export it to ONNX.

Usage (from the repo root, after make_measure_pages.py):
    .venv-train/bin/python tools/training/train_measures.py --data data/measure_pages/measures.yaml --weights DxpDet.pt

--weights is the model to start from. Starting from an earlier DxpDet.pt keeps some of what it learned from handwriting.
The exported model is written next to the training run; copy it to recognition/model/DxpDet.onnx to use it.
"""
import argparse
import os

import torch
from ultralytics import YOLO


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--data', default='data/measure_pages/measures.yaml')
    ap.add_argument('--weights', default='yolov8n.pt')
    ap.add_argument('--epochs', type=int, default=12)
    ap.add_argument('--batch', type=int, default=8)
    ap.add_argument('--lr', type=float, default=0.001)
    ap.add_argument('--fraction', type=float, default=1.0, help='share of the pages to use (for a quick trial)')
    ap.add_argument('--name', default='dxp')
    args = ap.parse_args()
    device = 'mps' if torch.backends.mps.is_available() else 0 if torch.cuda.is_available() else 'cpu'
    model = YOLO(args.weights)
    model.train(data=args.data, imgsz=960, epochs=args.epochs, batch=args.batch, device=device, fraction=args.fraction,
                project=os.path.abspath('data/runs'), name=args.name, patience=6, workers=4, seed=0, cos_lr=True, plots=False,
                optimizer='AdamW', lr0=args.lr, warmup_epochs=1, max_det=300,
                # Mirrored or stitched-together music is not music, so those augmentations are off.
                fliplr=0.0, flipud=0.0, mosaic=0.0, erasing=0.0, degrees=0.5, translate=0.05, scale=0.25, hsv_h=0.0, hsv_s=0.0)
    best = YOLO(model.trainer.best)
    print('ONNX:', best.export(format='onnx', imgsz=960, opset=19, simplify=False))


if __name__ == '__main__':
    main()
