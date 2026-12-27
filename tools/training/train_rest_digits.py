"""Train the small digit reader for multi-measure rests (the bold number above a thick bar).

Draws digits in music and book fonts, plus letters and other marks that can sit in the same place, blurs and
distorts them, and trains a two-layer network. The weights are small enough to keep in the repo.

Usage (macOS, from the repo root; same setup as make_meter_crops.py):
    .venv-train/bin/python tools/training/train_rest_digits.py
"""
import argparse
import glob
import os
import sys
from pathlib import Path

import cv2
import numpy as np
import torch
import verovio
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent.parent
sys.path.insert(0, str(ROOT / 'recognition'))
from Tool.MultiRest import OTHER, normalize  # noqa: E402

MAC = '/System/Library/Fonts/Supplemental/'
MUSIC = [os.path.expanduser('~/Library/Fonts/Bravura.ttf'), os.path.expanduser('~/Library/Fonts/Leipzig.ttf')] + \
        glob.glob(str(Path(verovio.__file__).parent / 'data/fonts/*.woff2'))
# (file, index inside the file): bold and black serif faces, like the numbers in printed parts
BOOK = [(MAC + f, i) for f, i in [
    ('Times New Roman Bold.ttf', 0), ('Bodoni 72.ttc', 2), ('Didot.ttc', 2), ('Georgia Bold.ttf', 0), ('Baskerville.ttc', 1), ('Rockwell.ttc', 2),
    ('SuperClarendon.ttc', 4), ('SuperClarendon.ttc', 7), ('Cochin.ttc', 1), ('Hoefler Text.ttc', 1), ('Charter.ttc', 3), ('Arial Bold.ttf', 0),
    ('Times New Roman.ttf', 0)]] + [('/System/Library/Fonts/Palatino.ttc', 2), ('/System/Library/Fonts/Times.ttc', 1)]
LETTERS = 'abcdefghijklmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ.-*&()?!#=/'


def glyph(font, char):
    """The character as a tight dark-on-white picture, or None if the font does not have it."""
    image = Image.new('L', (320, 320), 255)
    ImageDraw.Draw(image).text((80, 200), char, font=font, fill=0, anchor='ls')
    a = np.array(image)
    ys, xs = np.where(a < 128)
    if len(ys) < 40 or np.ptp(xs) < 4 or np.ptp(ys) < 8:
        return None
    return a[ys.min():ys.max() + 1, xs.min():xs.max() + 1]


def load_glyphs():
    out = []
    for path in MUSIC:
        try:
            font = ImageFont.truetype(path, 160)
            digits = [(glyph(font, chr(0xE080 + d)), d) for d in range(10)]  # SMuFL time-signature digits
        except OSError:
            continue
        shapes = {g.tobytes() for g, _ in digits if g is not None}
        if len(shapes) == 10:  # fewer means the font has no such digits and draws the same empty box
            out.append((os.path.basename(path), digits, []))
    for path, index in BOOK:
        try:
            font = ImageFont.truetype(path, 110, index=index)
        except OSError:
            continue
        out.append((f'{os.path.basename(path)}#{index}', [(glyph(font, str(d)), d) for d in range(10)], [(glyph(font, c), OTHER) for c in LETTERS]))
    return out


def degrade(g, rng):
    """A glyph the way it reaches the reader: small, blurred, a little slanted, thicker or thinner, noisy."""
    h, w = g.shape
    height = rng.uniform(13, 42)
    scale = height / h
    wide = scale * rng.uniform(0.82, 1.2)
    pad = 6
    W, H = int(w * wide) + 2 * pad, int(height) + 2 * pad
    M = np.float32([[wide, rng.uniform(-0.12, 0.12) * scale, pad], [rng.uniform(-0.06, 0.06) * scale, scale, pad]])
    if rng.random() < 0.5:
        k = np.ones((rng.integers(2, 6),) * 2, np.uint8)
        g = cv2.erode(g, k) if rng.random() < 0.6 else cv2.dilate(g, k)
    out = cv2.warpAffine(cv2.GaussianBlur(g, (0, 0), 0.4 / scale), M, (W, H), borderValue=255, flags=cv2.INTER_LINEAR).astype(np.float32)
    out = cv2.GaussianBlur(out, (0, 0), rng.uniform(0.05, 0.075) * height * rng.uniform(0.2, 1.7))
    paper, ink = rng.uniform(130, 255), rng.uniform(0, 70)
    out = ink + out / 255 * (paper - ink) + rng.normal(0, rng.uniform(0, 6), out.shape)
    out = np.clip(out, 0, 255).astype(np.uint8)
    dark = out < paper * rng.uniform(0.38, 0.74)
    ys, xs = np.where(dark)
    if len(ys) < 10:
        return None
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    cut = rng.integers(0, 3, 4) if rng.random() < 0.3 else (0, 0, 0, 0)  # the box is not always exact
    box = out[y0 + cut[0]:y1 - cut[1], x0 + cut[2]:x1 - cut[3]]
    return normalize(box, paper) if min(box.shape) > 3 else None


def make_set(fonts, count, rng):
    xs, ys = [], []
    while len(xs) < count:
        _, digits, letters = fonts[rng.integers(len(fonts))]
        pool = letters if letters and rng.random() < 0.35 else digits
        g, label = pool[rng.integers(len(pool))]
        x = degrade(g, rng) if g is not None else None
        if x is not None:
            xs.append(x)
            ys.append(label)
    return torch.tensor(np.array(xs), dtype=torch.float32), torch.tensor(ys)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--count', type=int, default=120_000)
    ap.add_argument('--out', default=str(ROOT / 'recognition/Tool/rest_digits.npz'))
    args = ap.parse_args()
    rng = np.random.default_rng(3_000_000)
    torch.manual_seed(0)
    fonts = load_glyphs()
    held = [f for f in fonts if f[0].startswith(('Georgia', 'Leipzig.ttf', 'Charter'))]  # never trained on, to check it generalizes
    train = [f for f in fonts if f not in held and not f[0].startswith('Leipzig')]
    print('train:', [f[0] for f in train], '\nheld out:', [f[0] for f in held])
    x, y = make_set(train, args.count, rng)
    tx, ty = make_set(held, 6000, rng)
    net = torch.nn.Sequential(torch.nn.Linear(x.shape[1], 128), torch.nn.ReLU(), torch.nn.Dropout(0.2), torch.nn.Linear(128, 11))
    opt = torch.optim.AdamW(net.parameters(), 2e-3, weight_decay=1e-2)
    epochs, batch = 14, 256
    plan = torch.optim.lr_scheduler.OneCycleLR(opt, 4e-3, total_steps=epochs * (len(x) // batch))
    for epoch in range(epochs):
        net.train()
        order = torch.randperm(len(x))
        for i in range(len(x) // batch):
            b = order[i * batch:(i + 1) * batch]
            loss = torch.nn.functional.cross_entropy(net(x[b]), y[b], label_smoothing=0.02)
            opt.zero_grad()
            loss.backward()
            opt.step()
            plan.step()
        net.eval()
        with torch.no_grad():
            guess = net(tx).argmax(1)
        real = ty != OTHER
        print(f'epoch {epoch + 1}: held-out fonts, digits right {(guess[real] == ty[real]).float().mean():.4f}, '
              f'letters taken for digits {(guess[~real] != OTHER).float().mean():.4f}')
    np.savez_compressed(args.out, **{k: v.detach().numpy().astype(np.float16) for k, v in
                                     dict(w1=net[0].weight, b1=net[0].bias, w2=net[3].weight, b2=net[3].bias).items()})
    print(args.out, os.path.getsize(args.out), 'bytes')


if __name__ == '__main__':
    main()
