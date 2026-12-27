"""Make labeled pages for training DxpDet, the measure detector for single-staff music.

Writes random solo parts (melody and percussion), engraves them with Verovio, makes them look scanned or
photographed, and passes them through the recognizer's own straightening step, so the training pages look
exactly like what DxpDet sees at run time. Verovio's SVG says where every measure is, so labels are exact.

Usage (from the repo root; same setup as make_meter_crops.py):
    .venv-train/bin/python tools/training/make_measure_pages.py --out data/measure_pages

Output is the Ultralytics YOLO layout: images/{train,val}, labels/{train,val}, measures.yaml.
"""
import argparse
import multiprocessing as mp
import os
import random
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

import cairosvg
import cv2
import numpy as np
import verovio

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parent / 'benchmark'), str(HERE.parent.parent / 'recognition')]
from mac_fonts import load_music_fonts_on_mac  # noqa: E402
from make_meter_crops import CLASSES, SVG, beams, durations, meter_len, TYPES, time_xml  # noqa: E402
from Tool import CvTool  # noqa: E402

# Room above and below the staff, in staff heights: the median of the first DxpDet's boxes.
# JP, which reads the time signature inside the box, was trained on boxes like these.
PAD = 0.72
WORDS = ['Allegro', 'Andante', 'Moderato', 'With energy', 'Slowly', 'Vivace', 'March tempo', 'hard mallets', 'To Sn. Dr.', 'solo', 'rit.', 'a tempo']
PARTS = ['Flute', 'Oboe', 'Violin', 'Viola', 'Cello', 'Clarinet in Bb', 'Trumpet', 'Percussion 1', 'Percussion 2', 'Snare Drum', 'Timpani', 'Marimba', '']
TITLES = ['Etude', 'Study No. {}', 'Solo {}', 'March', 'Percussion {}', 'Excerpt {}', 'Concert Piece', 'Movement {}']


# ---------------------------------------------------------------- random music

def notes(total, low, style):
    """One measure of notes. style: dict of how busy this piece is."""
    out = []
    durs = [1] * total if random.random() < style['dense'] and total <= 24 else durations(total)
    for dur, beam in zip(durs, beams(durs)):
        typ, dots = TYPES[dur]
        tail = f'<duration>{dur}</duration><voice>1</voice><type>{typ}</type>{"<dot/>" * dots}'
        if not beam and random.random() < style['rests']:
            out.append(f'<note><rest/>{tail}</note>')
            continue
        root = (random.choice([30, 31, 33, 35]) if style['drum'] else random.randint(0, 12) + (17 if low else 28))
        for n in range(random.choice([1, 1, 2, 3]) if style['chords'] else 1):
            step, octave = 'CDEFGAB'[(root + 2 * n) % 7], (root + 2 * n) // 7
            extra = ''.join(f'<{a}/>' for a in ('accent', 'staccato') if n == 0 and random.random() < style['marks'])
            lyric = (f'<lyric><syllabic>single</syllabic><text>{random.choice("RL")}</text></lyric>' if style['stickings'] and n == 0 else '')
            head = '<notehead>x</notehead>' if style['drum'] and random.random() < 0.15 else ''
            out.append('<note>' + ('<chord/>' if n else '') + f'<pitch><step>{step}</step><octave>{octave}</octave></pitch>{tail}{head}'
                       + (beam if n == 0 else '') + (f'<notations><articulations>{extra}</articulations></notations>' if extra else '')
                       + lyric + '</note>')
    return ''.join(out)


def direction(kind, place='above'):
    return f'<direction placement="{place}"><direction-type>{kind}</direction-type></direction>'


def make_piece():
    drum = random.random() < 0.35
    style = dict(drum=drum, dense=random.choice([0, 0, 0.2, 0.6]), rests=random.choice([0.05, 0.15, 0.4]), chords=random.random() < 0.2,
                 marks=random.choice([0, 0.05, 0.2]), stickings=drum and random.random() < 0.3)
    empty, multi = random.choice([0, 0.03, 0.3]), random.choice([0, 0, 0, 0.12, 0.25])
    change = random.choice([0, 0, 0.05, 0.4])
    clef = ('percussion', 2) if drum else random.choice([('G', 2)] * 3 + [('F', 4)] * 2 + [('C', 3)])
    meter, out, number = random.choice(CLASSES), [], 0
    for _ in range(random.randint(6, 75)):
        number += 1
        first = number == 1
        attrs = '<divisions>4</divisions>' if first else ''
        if (first and not drum) or random.random() < 0.02:
            attrs += f'<key><fifths>{random.randint(-6, 6)}</fifths></key>'
        if first or random.random() < change:
            meter = meter if first else random.choice(CLASSES)
            attrs += time_xml(meter)
        if first:
            attrs += f'<clef><sign>{clef[0]}</sign><line>{clef[1]}</line></clef>'
        total = meter_len(meter)
        rest = f'<note><rest measure="yes"/><duration>{total}</duration><voice>1</voice></note>'
        bars = random.randint(2, 12) if random.random() < multi else 0
        if bars:
            attrs += f'<measure-style><multiple-rest>{bars}</multiple-rest></measure-style>'
        x = f'<attributes>{attrs}</attributes>' if attrs else ''
        if random.random() < 0.04:
            x = '<barline location="left"><bar-style>heavy-light</bar-style><repeat direction="forward"/></barline>' + x
        if first and random.random() < 0.8:
            mark = f'<direction-type><metronome><beat-unit>quarter</beat-unit><per-minute>{random.randint(40, 200)}</per-minute></metronome></direction-type>'
            x += (f'<direction placement="above"><direction-type><words font-weight="bold">{random.choice(WORDS)}</words></direction-type>'
                  f'{mark if random.random() < 0.7 else ""}</direction>')
        elif random.random() < 0.05:
            x += direction(f'<words>{random.choice(WORDS)}</words>')
        if random.random() < 0.05:
            x += direction(f'<rehearsal>{random.choice(["A", "B", "C", str(number)])}</rehearsal>')
        if random.random() < 0.12:
            x += direction(f'<dynamics><{random.choice(["p", "f", "mf", "pp", "ff"])}/></dynamics>', 'below')
        wedge = not bars and random.random() < 0.1
        if wedge:
            x += direction(f'<wedge type="{random.choice(["crescendo", "diminuendo"])}"/>', 'below')
        x += rest if bars or random.random() < empty else notes(total, clef[0] == 'F', style)
        if wedge:
            x += direction('<wedge type="stop"/>', 'below')
        if random.random() < 0.05:
            x += random.choice(['<barline location="right"><bar-style>light-light</bar-style></barline>',
                                '<barline location="right"><bar-style>light-heavy</bar-style><repeat direction="backward"/></barline>'])
        out.append(f'<measure number="{number}">{x}</measure>')
        for _ in range(bars - 1):
            number += 1
            out.append(f'<measure number="{number}">{rest}</measure>')
    title = random.choice(TITLES).format(random.randint(1, 40))
    return ('<?xml version="1.0" encoding="UTF-8"?><score-partwise version="3.1">'
            f'<work><work-title>{title}</work-title></work><identification><creator type="composer">A. Composer</creator></identification>'
            f'<part-list><score-part id="P1"><part-name>{random.choice(PARTS)}</part-name></score-part></part-list>'
            f'<part id="P1">{"".join(out)}</part></score-partwise>')


# ---------------------------------------------------------------- engraving

def staff_boxes(root):
    """[x0, y0, x1, y1] of every measure's staff lines, in the SVG's own units."""
    boxes = []
    for measure in root.iter(SVG + 'g'):
        if measure.get('class') != 'measure':
            continue
        lines = [list(map(float, m.groups())) for staff in measure.findall(SVG + 'g') if staff.get('class') == 'staff'
                 for p in staff.findall(SVG + 'path')
                 if (m := re.match(r'M([-\d.]+) ([-\d.]+) L([-\d.]+) ([-\d.]+)$', p.get('d')))]
        if lines:
            a = np.array(lines)
            boxes.append([a[:, 0].min(), a[:, 1].min(), a[:, 2].max(), a[:, 3].max()])
    return boxes


def engrave():
    """Returns (gray page, measure boxes with room above and below, in pixels)."""
    tk = verovio.toolkit()
    side = random.randint(40, 220)
    tk.setOptions({'pageWidth': 2100, 'pageHeight': random.randint(2700, 2970), 'scale': random.randint(33, 62), 'adjustPageHeight': False,
                   'pageMarginLeft': side, 'pageMarginRight': side, 'pageMarginTop': random.randint(40, 250), 'pageMarginBottom': random.randint(30, 150),
                   'footer': 'none', 'header': random.choice(['auto', 'auto', 'none']), 'breaks': 'auto', 'font': random.choice(['Leipzig', 'Bravura']),
                   'spacingLinear': random.uniform(0.15, 0.34), 'spacingNonLinear': random.uniform(0.5, 0.66), 'spacingSystem': random.randint(3, 14),
                   'mnumInterval': random.choice([0, 0, 1, 5]), 'justifyVertically': random.random() < 0.3,
                   'staffLineWidth': random.uniform(0.1, 0.2), 'barLineWidth': random.uniform(0.2, 0.45)})
    if not tk.loadData(make_piece()):
        return None
    root = ET.fromstring(tk.renderToSVG(random.randint(1, tk.getPageCount())))
    boxes = staff_boxes(root)
    if not boxes:
        return None
    view = root.find(SVG + 'svg').get('viewBox').split()
    margin = list(map(float, re.search(r'translate\(([-\d.]+), ([-\d.]+)\)', root.find(f".//{SVG}g[@class='page-margin']").get('transform')).groups()))
    png = cairosvg.svg2png(bytestring=ET.tostring(root), output_width=1654, background_color='white')
    page = cv2.imdecode(np.frombuffer(png, np.uint8), cv2.IMREAD_GRAYSCALE)
    unit = 1654 / float(view[2])
    b = np.array(boxes)
    room = PAD * (b[:, 3] - b[:, 1])
    b[:, 1] -= room
    b[:, 3] += room
    b[:, [0, 2]] += margin[0]
    b[:, [1, 3]] += margin[1]
    return page, b * unit


# ---------------------------------------------------------------- scan / photo look

def to_points(boxes):
    """Boxes to their corners and edge midpoints, so bent and tilted measures still get tight boxes."""
    return np.array([[[x, y] for y in (y0, y1) for x in (x0, (x0 + x1) / 2, x1)] for x0, y0, x1, y1 in boxes], np.float32)


def move(points, M):
    return cv2.perspectiveTransform(points.reshape(-1, 1, 2), M.astype(np.float64)).reshape(points.shape)


def photograph(page, points, rng):
    """A page lying on a desk, photographed by hand: perspective, tilt, a slight bend, shadows, blur, noise, JPEG."""
    h, w = page.shape
    if rng.random() < 0.4:  # paper that does not lie flat
        bend, phase, waves = rng.uniform(2, 14), rng.uniform(0, 6.28), rng.uniform(0.5, 1.2) * np.pi / w
        xs, ys = np.meshgrid(np.arange(w, dtype=np.float32), np.arange(h, dtype=np.float32))
        page = cv2.remap(page, xs, ys - np.float32(bend) * np.sin(xs * np.float32(waves) + np.float32(phase)), cv2.INTER_LINEAR, borderValue=255)
        points = points.copy()
        points[..., 1] += bend * np.sin(points[..., 0] * waves + phase)
    left, right, top, bottom = (rng.uniform(0.0, 0.16 if rng.random() < 0.3 else 0.07, 4) * w).astype(int)
    W, H = w + left + right, h + top + bottom
    d = rng.uniform(0, 0.045) * w
    src = np.float32([[0, 0], [w, 0], [w, h], [0, h]])
    dst = src + [left, top] + rng.uniform(-d, d, (4, 2))
    M = cv2.getPerspectiveTransform(src, dst.astype(np.float32))
    M = np.vstack([cv2.getRotationMatrix2D((W / 2, H / 2), rng.uniform(-4, 4), 1), [0, 0, 1]]) @ M
    paper, ink = rng.uniform(190, 255), rng.uniform(0, 70)
    desk = np.full((H, W), rng.uniform(20, 170), np.float32)
    if rng.random() < 0.5:  # wood grain, cloth, a music stand
        grain = cv2.resize(rng.normal(0, rng.uniform(5, 30), (rng.integers(4, 200), rng.integers(4, 60))).astype(np.float32), (W, H))
        desk += grain
    inside = cv2.warpPerspective(np.full((h, w), 1, np.float32), M, (W, H))
    out = cv2.warpPerspective(ink + page.astype(np.float32) / 255 * (paper - ink), M, (W, H), borderValue=0) * inside + desk * (1 - inside)
    out *= np.linspace(rng.uniform(0.6, 1), rng.uniform(0.75, 1.05), W)[None] * np.linspace(rng.uniform(0.7, 1), rng.uniform(0.8, 1.05), H)[:, None]
    if rng.random() < 0.3:  # the shadow of a hand or phone
        shade = np.ones((H, W), np.float32)
        cv2.circle(shade, (int(rng.uniform(0, W)), int(rng.uniform(0, H))), int(rng.uniform(0.15, 0.5) * W), rng.uniform(0.6, 0.9), -1)
        small = cv2.GaussianBlur(cv2.resize(shade, (W // 8, H // 8)), (0, 0), W / 8 * rng.uniform(0.02, 0.08))
        out *= cv2.resize(small, (W, H))
    out = cv2.GaussianBlur(out, (0, 0), rng.uniform(0.5, 1.9))
    out += rng.normal(0, rng.uniform(1, 8), out.shape)
    return np.clip(out, 0, 255).astype(np.uint8), move(points, M)


def scan(page, points, rng):
    """A flat scan or PDF page: nearly straight, clean or slightly faded."""
    h, w = page.shape
    if rng.random() < 0.4:
        k = np.ones((2, 2), np.uint8)
        page = cv2.erode(page, k) if rng.random() < 0.6 else cv2.dilate(page, k)
    M = np.vstack([cv2.getRotationMatrix2D((w / 2, h / 2), rng.uniform(-1, 1) if rng.random() < 0.5 else 0, 1), [0, 0, 1]])
    paper, ink = rng.uniform(225, 255), rng.uniform(0, 90)
    out = cv2.warpPerspective(ink + page.astype(np.float32) / 255 * (paper - ink), M, (w, h), borderValue=paper)
    out += rng.normal(0, rng.uniform(0, 5), out.shape)
    return np.clip(out, 0, 255).astype(np.uint8), move(points, M)


def straighten(img, points):
    """ImgProcess.Imgool(crop=False) from recognition/MainServer.py, also applied to the points."""
    h, w = img.shape[:2]
    s = 2048 / w
    r = cv2.resize(img, (2048, int(h * s)), interpolation=cv2.INTER_AREA)
    pad = np.zeros((r.shape[0] + 200, r.shape[1] + 200, 3), np.uint8)
    pad[100:100 + r.shape[0], 100:100 + r.shape[1]] = r
    H, W = pad.shape[:2]
    try:
        angle = CvTool.GetAngle(cv2.resize(pad, (W // 2, H // 2), interpolation=cv2.INTER_AREA), 0, 0)
    except Exception:
        angle = 0.0
    M = np.vstack([cv2.getRotationMatrix2D((W // 4, H // 4), angle, 1.0), [0, 0, 1]]) @ np.float64([[s / 2, 0, 50], [0, s / 2, 50], [0, 0, 1]])
    return CvTool.GetRotatedPage(pad)[0], move(points, M), angle


def one_page(job):
    seed, split, out = job
    random.seed(seed)
    rng = np.random.default_rng(seed)
    made = engrave()
    if made is None:
        return 0
    page, boxes = made
    img, points = (photograph if rng.random() < 0.65 else scan)(page, to_points(boxes), rng)
    if rng.random() < 0.7:
        img = cv2.imdecode(cv2.imencode('.jpg', img, [cv2.IMWRITE_JPEG_QUALITY, int(rng.integers(45, 95))])[1], cv2.IMREAD_GRAYSCALE)
    img, points, angle = straighten(cv2.cvtColor(img, cv2.COLOR_GRAY2BGR), points)
    if abs(angle) > 12:
        return 0  # the page outline was misread; nothing to learn from a page turned that far
    h, w = img.shape
    # Same black padding (right and bottom) as recognition/DetTool/YoloCvnn.py uses at run time
    side = max(h, w)
    square = np.zeros((side, side), np.uint8)
    square[:h, :w] = img
    x0, y0 = np.clip(points[..., 0].min(1), 0, w), np.clip(points[..., 1].min(1), 0, h)
    x1, y1 = np.clip(points[..., 0].max(1), 0, w), np.clip(points[..., 1].max(1), 0, h)
    cv2.imwrite(f'{out}/images/{split}/{seed}.jpg', cv2.resize(square, (960, 960), interpolation=cv2.INTER_LINEAR), [cv2.IMWRITE_JPEG_QUALITY, 95])
    with open(f'{out}/labels/{split}/{seed}.txt', 'w') as f:
        for a, b, c, d in zip(x0, y0, x1, y1):
            if c - a > 8 and d - b > 8:
                f.write('0 %.6f %.6f %.6f %.6f\n' % ((a + c) / 2 / side, (b + d) / 2 / side, (c - a) / side, (d - b) / side))
    return len(boxes)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--out', default='data/measure_pages')
    ap.add_argument('--pages', type=int, default=3000, help='training pages; val gets 1/10 as many')
    ap.add_argument('--seed', type=int, default=5_000_000, help='the benchmark uses small seeds; keep these far apart')
    ap.add_argument('--workers', type=int, default=max(1, (os.cpu_count() or 2) - 3))
    args = ap.parse_args()
    out = os.path.abspath(args.out)
    if os.path.exists(f'{out}/images'):
        sys.exit(f'{out} already has pages. Use a new --out folder.')
    jobs, seed = [], args.seed
    for split, n in {'train': args.pages, 'val': args.pages // 10}.items():
        os.makedirs(f'{out}/images/{split}')
        os.makedirs(f'{out}/labels/{split}')
        jobs += [(seed + k, split, out) for k in range(n)]
        seed += n
    with mp.get_context('spawn').Pool(args.workers, initializer=load_music_fonts_on_mac) as pool:
        counts = pool.map(one_page, jobs, chunksize=8)
    with open(f'{out}/measures.yaml', 'w') as f:
        f.write(f'path: {out}\ntrain: images/train\nval: images/val\nnames:\n  0: measure\n')
    print(f'{sum(c > 0 for c in counts)} pages, {sum(counts)} measures, {counts.count(0)} skipped')


if __name__ == '__main__':
    main()
