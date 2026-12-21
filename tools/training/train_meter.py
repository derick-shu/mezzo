"""Train JP, the time-signature detector, and export it to ONNX.

Usage (from the repo root, after make_meter_crops.py):
    .venv-train/bin/python tools/training/train_meter.py --data data/meter_crops/meter.yaml --weights yolov8s.pt

--weights is the model to start from. Starting from an earlier JP.pt keeps what it learned from real scores.
The exported model is written next to the training run; copy it to recognition/model/JP.onnx to use it.
"""
import argparse
import os

import torch
from ultralytics import YOLO


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--data', default='data/meter_crops/meter.yaml')
    ap.add_argument('--weights', default='yolov8s.pt')
    ap.add_argument('--epochs', type=int, default=30)
    ap.add_argument('--batch', type=int, default=32)
    ap.add_argument('--lr', type=float, default=0.0005, help='starting learning rate; use less when fine-tuning a good model')
    ap.add_argument('--fraction', type=float, default=1.0, help='share of the training crops to use (for a quick trial)')
    ap.add_argument('--name', default='jp')
    ap.add_argument('--resume', metavar='LAST_PT', help="continue an interrupted run from its weights/last.pt (keeps that run's settings)")
    args = ap.parse_args()
    device = 'mps' if torch.backends.mps.is_available() else 0 if torch.cuda.is_available() else 'cpu'
    if args.resume:
        model = YOLO(args.resume)
        model.train(resume=True, device=device)
    else:
        model = YOLO(args.weights)
        model.train(data=args.data, imgsz=320, epochs=args.epochs, batch=args.batch, device=device, fraction=args.fraction,
                    project=os.path.abspath('data/runs'), name=args.name, patience=8, workers=4, seed=0, cos_lr=True, plots=False,
                    optimizer='AdamW', lr0=args.lr, warmup_epochs=1,
                    # Mirrored or stitched-together music is not music, so those augmentations are off.
                    fliplr=0.0, flipud=0.0, mosaic=0.0, erasing=0.0, degrees=0.5, translate=0.05, scale=0.15, hsv_h=0.0, hsv_s=0.0)
    best = YOLO(model.trainer.best)
    print('ONNX:', best.export(format='onnx', imgsz=320, opset=19, simplify=False))


if __name__ == '__main__':
    main()
