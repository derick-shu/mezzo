"""Make labeled measure crops for training JP, the time-signature detector.

JP never sees a whole page. At run time the recognizer finds each measure, cuts it out, and asks JP
"is there a time signature in here, and which one?". This script makes training pictures of exactly
that kind: it writes random music, engraves it with Verovio, makes it look scanned or photographed,
and cuts out the measures. Verovio's SVG says where every time signature is, so labels are exact.

Usage (from the repo root):
    .venv-train/bin/pip install verovio cairosvg fonttools brotli
    .venv-train/bin/python tools/benchmark/install_fonts.py
    .venv-train/bin/python tools/training/make_meter_crops.py --out data/meter_crops

Output is the Ultralytics YOLO layout: images/{train,val,heldout}, labels/{...}, meter.yaml.
"heldout" uses a digit style that never appears in training, to check JP did not just memorize fonts.
"""
import argparse
import logging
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
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.svgLib.path import parse_path
from fontTools.ttLib import TTFont

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / 'benchmark'))
from mac_fonts import load_music_fonts_on_mac  # noqa: E402

logging.getLogger('fontTools').setLevel(logging.ERROR)

# The first 10 keep the order JP was first trained with, so old and new class numbers agree.
CLASSES = ['3-4', '9-8', '4-4', '12-8', '6-8', '3-2', '3-8', '2-2', '6-4', '8-8', '2-4', '5-4', '7-8', 'C', 'C|']

MAC = '/System/Library/Fonts/Supplemental/'
VEROVIO_FONTS = str(Path(verovio.__file__).parent / 'data' / 'fonts') + '/'
TEXT_FONTS = [(VEROVIO_FONTS + 'Tinos-Bold.woff2', 0), (MAC + 'Times New Roman Bold.ttf', 0),
              (MAC + 'Bodoni 72.ttc', 2), ('/System/Library/Fonts/Palatino.ttc', 2), (MAC + 'Arial Bold.ttf', 0)]
HELDOUT_FONT = (MAC + 'Baskerville.ttc', 1)
SVG = '{http://www.w3.org/2000/svg}'
HREF = '{http://www.w3.org/1999/xlink}href'
TYPES = {1: ('16th', 0), 2: ('eighth', 0), 3: ('eighth', 1), 4: ('quarter', 0), 6: ('quarter', 1),
         8: ('half', 0), 12: ('half', 1), 16: ('whole', 0)}


# ---------------------------------------------------------------- random music

def meter_len(m):
    """Length of a measure in 16th notes."""
    b, t = (4, 4) if m == 'C' else (2, 2) if m == 'C|' else map(int, m.split('-'))
    return b * 16 // t


def durations(total):
    choices = random.choice([[2, 2, 2, 4], [1, 1, 2, 2, 4], [4, 4, 8, 2], [4, 6, 2, 8], [8, 12, 16, 4]])
    out = []
    while total:
        fits = [d for d in choices if d <= total] or [max(d for d in TYPES if d <= total)]
        out.append(random.choice(fits))
        total -= out[-1]
    return out


def beams(durs):
    """Beam runs of up to four equal eighths or 16ths, like printed music."""
    tags, i = [''] * len(durs), 0
    while i < len(durs):
        n = 1
        while i + n < len(durs) and n < 4 and durs[i + n] == durs[i] and durs[i] <= 2:
            n += 1
        if n > 1 and random.random() < 0.85:
            for k in range(n):
                state = 'begin' if k == 0 else 'end' if k == n - 1 else 'continue'
                tags[i + k] = ''.join(f'<beam number="{b}">{state}</beam>' for b in range(1, 2 if durs[i] == 2 else 3))
        i += n
    return tags


def staff_notes(total, staff, low, busy):
    out = []
    voice = 1 if staff < 2 else 1 + 4 * (staff - 1)
    durs = durations(total)
    for dur, beam in zip(durs, beams(durs)):
        typ, dots = TYPES[dur]
        tail = f'<duration>{dur}</duration><voice>{voice}</voice><type>{typ}</type>{"<dot/>" * dots}'
        if not beam and random.random() < 0.12:
            out.append(f'<note><rest/>{tail}<staff>{staff}</staff></note>')
            continue
        root = random.randint(0, 11) + (16 if low else 28)
        size = random.choice([1, 1, 1, 2, 3]) if busy else 1
        for n in range(size):
            step, octave = 'CDEFGAB'[(root + 2 * n) % 7], (root + 2 * n) // 7
            alter, sign = random.choice([(1, 'sharp'), (-1, 'flat'), (0, 'natural')]) if random.random() < 0.1 else (None, None)
            notations = ''
            if n == 0 and busy and random.random() < 0.15:  # fingering: stray digits that are not a meter
                notations += f'<technical><fingering>{random.randint(1, 5)}</fingering></technical>'
            if n == 0 and random.random() < 0.08:
                notations += '<articulations><staccato/></articulations>'
            out.append('<note>' + ('<chord/>' if n else '') + f'<pitch><step>{step}</step>'
                       + (f'<alter>{alter}</alter>' if sign else '') + f'<octave>{octave}</octave></pitch>{tail}'
                       + (f'<accidental>{sign}</accidental>' if sign else '') + f'<staff>{staff}</staff>' + (beam if n == 0 else '')
                       + (f'<notations>{notations}</notations>' if notations else '') + '</note>')
    return ''.join(out)


def time_xml(m):
    if m == 'C':
        return '<time symbol="common"><beats>4</beats><beat-type>4</beat-type></time>'
    if m == 'C|':
        return '<time symbol="cut"><beats>2</beats><beat-type>2</beat-type></time>'
    return '<time><beats>{}</beats><beat-type>{}</beat-type></time>'.format(*m.split('-'))


def make_piece():
    staves = random.choices([1, 2, 3], [45, 50, 5])[0]
    busy = random.random() < 0.6
    clefs = [('G', 2), ('F', 4), ('F', 4)][:staves] if staves > 1 else [random.choice([('G', 2)] * 3 + [('F', 4), ('C', 3)])]
    meter, out = random.choice(CLASSES), []
    for number in range(1, random.randint(4, 9)):
        attrs = '<divisions>4</divisions>' if number == 1 else ''
        if number == 1 or random.random() < 0.15:
            attrs += f'<key><fifths>{random.randint(-6, 6)}</fifths></key>'
        if number == 1 or random.random() < 0.55:
            if number > 1:
                meter = random.choice([m for m in CLASSES if m != meter])
            # 1 in 8 pieces starts without a printed meter: a first measure is not proof of one
            if number > 1 or random.random() > 0.125:
                attrs += time_xml(meter)
        if number == 1:
            attrs += f'<staves>{staves}</staves>' + ''.join(
                f'<clef number="{s}"><sign>{sign}</sign><line>{line}</line></clef>' for s, (sign, line) in enumerate(clefs, 1))
        x = f'<measure number="{number}">' + (f'<attributes>{attrs}</attributes>' if attrs else '')
        if random.random() < 0.25:
            x += (f'<direction placement="{random.choice(["above", "below"])}"><direction-type><dynamics><{random.choice(["p", "f", "mf", "pp"])}/>'
                  '</dynamics></direction-type><staff>1</staff></direction>')
        if random.random() < (0.5 if number == 1 else 0.05):  # tempo marks: more numbers that are not a meter
            words = f'<direction-type><words font-weight="bold">{random.choice(["Allegro", "Andante", "Vivace", "Largo"])}</words></direction-type>'
            x += (f'<direction placement="above">{words if random.random() < 0.6 else ""}<direction-type><metronome><beat-unit>quarter</beat-unit>'
                  f'<per-minute>{random.randint(40, 200)}</per-minute></metronome></direction-type><staff>1</staff></direction>')
        total = meter_len(meter)
        for s in range(1, staves + 1):
            if s > 1:
                x += f'<backup><duration>{total}</duration></backup>'
            x += staff_notes(total, s, clefs[s - 1][0] != 'G', busy)
        out.append(x + '</measure>')
    return ('<?xml version="1.0" encoding="UTF-8"?><score-partwise version="3.1"><part-list><score-part id="P1"><part-name/>'
            f'</score-part></part-list><part id="P1">{"".join(out)}</part></score-partwise>')


# ---------------------------------------------------------------- engraving and labels

def glyph_bounds(path):
    pen = BoundsPen(None)
    parse_path(path, pen)
    return pen.bounds


def load_digits(font_file, index):
    """Digit outlines scaled to the height of a printed time-signature digit (two staff spaces)."""
    if not os.path.exists(font_file):
        return None
    font = TTFont(font_file, fontNumber=index)
    glyphs, cmap, digits = font.getGlyphSet(), font.getBestCmap(), {}
    for d in '0123456789':
        svg, box = SVGPathPen(glyphs), BoundsPen(glyphs)
        glyphs[cmap[ord(d)]].draw(svg)
        glyphs[cmap[ord(d)]].draw(box)
        digits[d] = (svg.getCommands(), box.bounds)
    return digits


def swap_digits(svg_root, digits, stretch):
    """Redraw the time-signature digits in another font, at the same place and height."""
    for sig in svg_root.iter(SVG + 'g'):
        if sig.get('class') != 'meterSig':
            continue
        for use in list(sig.iter(SVG + 'use')):
            code = use.get(HREF)[1:5]
            if not 'E080' <= code <= 'E089':
                continue
            path, (x0, y0, x1, y1) = digits[code[3]]
            tx, ty = map(float, re.match(r'translate\(([-\d.]+), ([-\d.]+)\)', use.get('transform')).groups())
            s = 360 / (y1 - y0)
            use.tag = SVG + 'path'
            use.attrib.clear()
            use.set('d', path)
            use.set('transform', f'translate({tx - x0 * s * stretch}, {ty + 180 + y0 * s}) scale({s * stretch}, {-s})')
            use.set('stroke', 'none')
            use.set('bounds', f'{tx} {ty - 180} {tx + (x1 - x0) * s * stretch} {ty + 180}')


def add_stacked_fingerings(root, layout):
    """Print small stacked finger numbers inside some staves, as piano editions do. They look like a tiny
    time signature, and JP has to learn that they are not one."""
    page = root.find(f".//{SVG}g[@class='page-margin']")
    for (x0, y0, x1, _), _, _ in layout:
        if random.random() < 0.15:
            x, y, size = random.uniform(x0 + 0.3 * (x1 - x0), x1), y0 + random.uniform(100, 700), random.uniform(260, 380)
            for k in range(random.choice([2, 2, 3])):
                text = ET.SubElement(page, SVG + 'text', {'x': str(x), 'y': str(y + k * size * 0.78), 'font-size': f'{size}px', 'font-family': 'Times'})
                text.text = str(random.randint(1, 5))


def read_layout(root):
    """Return [(measure box, [(class, box), ...], number of staves), ...] in the SVG's own units."""
    bounds = {p.get('id')[:4]: glyph_bounds(p.get('d')) for p in root.find(SVG + 'defs').iter(SVG + 'path') if p.get('id')}
    measures = []
    for measure in root.iter(SVG + 'g'):
        if measure.get('class') != 'measure':
            continue
        lines, sigs = [], []
        for staff in measure.findall(SVG + 'g'):
            if staff.get('class') != 'staff':
                continue
            for p in staff.findall(SVG + 'path'):
                m = re.match(r'M([-\d.]+) ([-\d.]+) L([-\d.]+) ([-\d.]+)$', p.get('d'))
                if m:
                    lines.append(list(map(float, m.groups())))
            for sig in staff.iter(SVG + 'g'):
                if sig.get('class') != 'meterSig':
                    continue
                boxes, text = [], sig.get('meter')
                for el in sig:
                    if el.get('bounds'):
                        boxes.append(list(map(float, el.get('bounds').split())))
                    elif el.tag == SVG + 'use':
                        tx, ty, s = map(float, re.match(r'translate\(([-\d.]+), ([-\d.]+)\) scale\(([-\d.]+)', el.get('transform')).groups())
                        x0, y0, x1, y1 = bounds[el.get(HREF)[1:5]]
                        boxes.append([tx + x0 * s, ty - y1 * s, tx + x1 * s, ty - y0 * s])
                if boxes and text:
                    b = np.array(boxes)
                    sigs.append((CLASSES.index(text), [*b[:, :2].min(0), *b[:, 2:].max(0)]))
        if lines:
            a = np.array(lines)
            measures.append(([a[:, 0].min(), a[:, 1].min(), a[:, 2].max(), a[:, 3].max()], sigs, len(lines) // 5))
    return measures


def name_meters(root):
    """Write each time signature's class on its <g>, read from the glyphs before any font swap."""
    for sig in root.iter(SVG + 'g'):
        if sig.get('class') == 'meterSig':
            uses = [(u.get(HREF)[1:5], float(re.search(r', ([-\d.]+)\)', u.get('transform')).group(1))) for u in sig.iter(SVG + 'use')]
            if [c for c, _ in uses] in (['E08A'], ['E08B']):
                sig.set('meter', 'C' if uses[0][0] == 'E08A' else 'C|')
            elif uses:
                top = min(y for _, y in uses)
                name = ''.join(c[3] for c, y in uses if y == top) + '-' + ''.join(c[3] for c, y in uses if y != top)
                if name in CLASSES:
                    sig.set('meter', name)


# ---------------------------------------------------------------- scan / photo look

def distort(img, rng):
    """Degrade a clean render the way the recognizer sees it: small tilt left over after straightening,
    about half resolution, uneven light, blur, ink spread, noise, JPEG. Returns the image and 3x3 transform."""
    h, w = img.shape[:2]
    photo = rng.random() < 0.65
    scale = rng.uniform(0.45, 0.75)
    W, H = int(w * scale), int(h * scale)
    j = (0.012 if photo else 0.002) * W
    src = np.float32([[0, 0], [w, 0], [w, h], [0, h]])
    dst = np.float32([[0, 0], [W, 0], [W, H], [0, H]]) + rng.uniform(-j, j, (4, 2)).astype(np.float32)
    M = cv2.getPerspectiveTransform(src, dst)
    a = rng.uniform(-1.2, 1.2) if photo else rng.uniform(-0.4, 0.4)
    M = np.vstack([cv2.getRotationMatrix2D((W / 2, H / 2), a, 1), [0, 0, 1]]) @ M
    if rng.random() < 0.35:  # heavy or thin printing
        k = np.ones((2, 2), np.uint8)
        img = cv2.erode(img, k) if rng.random() < 0.7 else cv2.dilate(img, k)
    out = cv2.warpPerspective(cv2.GaussianBlur(img, (0, 0), 0.35 / scale), M, (W, H), borderValue=255).astype(np.float32)
    paper, ink = rng.uniform(150, 255) if photo else rng.uniform(225, 255), rng.uniform(0, 70)
    out = ink + out / 255 * (paper - ink)
    if photo:
        out *= np.linspace(rng.uniform(0.7, 1), rng.uniform(0.8, 1.05), W)[None] * np.linspace(rng.uniform(0.8, 1), rng.uniform(0.85, 1.05), H)[:, None]
        out = cv2.GaussianBlur(out, (0, 0), rng.uniform(0.3, 1.1))
    out += rng.normal(0, rng.uniform(0, 7), out.shape)
    out = np.clip(out, 0, 255).astype(np.uint8)
    if rng.random() < 0.7:
        out = cv2.imdecode(cv2.imencode('.jpg', out, [cv2.IMWRITE_JPEG_QUALITY, int(rng.integers(50, 95))])[1], cv2.IMREAD_GRAYSCALE)
    return out, M


def warp_box(box, M):
    x0, y0, x1, y1 = box
    p = cv2.perspectiveTransform(np.float32([[[x0, y0], [x1, y0], [x1, y1], [x0, y1]]]), M)[0]
    return [*p.min(0), *p.max(0)]


def one_piece(job):
    seed, split, out = job
    random.seed(seed)
    rng = np.random.default_rng(seed)
    tk = verovio.toolkit()
    tk.setOptions({'pageWidth': 2100, 'pageHeight': 2970, 'scale': random.randint(32, 60), 'adjustPageHeight': True, 'footer': 'none',
                   'header': 'none', 'font': random.choice(['Leipzig', 'Bravura']), 'spacingLinear': random.uniform(0.18, 0.35),
                   'spacingStaff': random.randint(6, 16), 'mnumInterval': random.choice([0, 0, 1])})
    if not tk.loadData(make_piece()):
        return []
    root = ET.fromstring(tk.renderToSVG(1))
    name_meters(root)
    if split == 'heldout':
        swap_digits(root, load_digits(*HELDOUT_FONT), 1.0)
    elif random.random() < 0.5:
        digits = load_digits(*random.choice(TEXT_FONTS))
        if digits:
            swap_digits(root, digits, random.uniform(0.95, 1.35))
    measures = read_layout(root)
    add_stacked_fingerings(root, measures)
    view = root.find(SVG + 'svg').get('viewBox').split()
    margin = list(map(float, re.search(r'translate\(([-\d.]+), ([-\d.]+)\)', root.find(f".//{SVG}g[@class='page-margin']").get('transform')).groups()))
    png = cairosvg.svg2png(bytestring=ET.tostring(root), output_width=1654, background_color='white')
    page = cv2.imdecode(np.frombuffer(png, np.uint8), cv2.IMREAD_GRAYSCALE)
    unit = 1654 / float(view[2])
    img, M = distort(page, rng)
    to_px = lambda b: warp_box([(b[0] + margin[0]) * unit, (b[1] + margin[1]) * unit, (b[2] + margin[0]) * unit, (b[3] + margin[1]) * unit], M)
    made = []
    for n, (box, sigs, staves) in enumerate(measures):
        if not sigs and random.random() < 0.35:
            continue  # keep roughly one empty measure for every two with a time signature
        x0, y0, x1, y1 = to_px(box)
        if staves == 1 and rng.random() < 0.85:
            # DxpDet, the single-staff detector, leaves 0.6 to 1.3 staff heights of room above and below
            staff = y1 - y0
            y0, y1 = y0 - staff * rng.uniform(0.45, 1.4), y1 + staff * rng.uniform(0.45, 1.2)
        # detector boxes are a few pixels off, and more on bad photos
        off = 10 if rng.random() < 0.15 else 4
        x0, y0, x1, y1 = np.array([x0, y0, x1, y1]) + rng.uniform(-off, off, 4)
        x0, y0, x1, y1 = max(0, int(x0)), max(0, int(y0)), min(img.shape[1], int(x1)), min(img.shape[0], int(y1))
        w, h = x1 - x0, y1 - y0
        if w < 20 or h < 15:
            continue
        # Same black padding (right and bottom) as recognition/DetTool/YoloCvnn.py uses at run time
        side = max(w, h)
        square = np.zeros((side, side), np.uint8)
        square[:h, :w] = img[y0:y1, x0:x1]
        labels = []
        for cls, sig in sigs:
            a, b, c, d = to_px(sig)
            a, b, c, d = max(a - x0, 0), max(b - y0, 0), min(c - x0, w), min(d - y0, h)
            # YOLO wants center and size as a fraction of the image
            labels.append((cls, (a + c) / 2 / side, (b + d) / 2 / side, (c - a) / side, (d - b) / side))
        if any(l[3] <= 0 or l[4] <= 0 for l in labels):
            continue
        name = f'{seed}_{n}'
        cv2.imwrite(f'{out}/images/{split}/{name}.png', square)
        with open(f'{out}/labels/{split}/{name}.txt', 'w') as f:
            f.writelines('%d %.6f %.6f %.6f %.6f\n' % l for l in labels)
        made.append(labels[0][0] if labels else -1)
    return [(split, c) for c in made]


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--out', default='data/meter_crops')
    ap.add_argument('--pieces', type=int, default=3000, help='training pieces (about 4 crops each); val and heldout get 1/10 each')
    ap.add_argument('--seed', type=int, default=1_000_000, help='the benchmark uses seed 7; keep these far apart')
    ap.add_argument('--workers', type=int, default=max(1, (os.cpu_count() or 2) - 3))
    args = ap.parse_args()
    out = os.path.abspath(args.out)
    if os.path.exists(f'{out}/images'):
        sys.exit(f'{out} already has crops. Use a new --out folder.')
    splits = {'train': args.pieces, 'val': args.pieces // 10, 'heldout': args.pieces // 10}
    if not os.path.exists(HELDOUT_FONT[0]):
        print('Held-out font not found (macOS only), skipping that split')
        splits.pop('heldout')
    jobs, seed = [], args.seed
    for split, n in splits.items():
        os.makedirs(f'{out}/images/{split}')
        os.makedirs(f'{out}/labels/{split}')
        jobs += [(seed + k, split, out) for k in range(n)]
        seed += n
    with mp.get_context('spawn').Pool(args.workers, initializer=load_music_fonts_on_mac) as pool:
        made = [r for rs in pool.imap_unordered(one_piece, jobs, chunksize=8) for r in rs]
    with open(f'{out}/meter.yaml', 'w') as f:
        f.write(f'path: {out}\ntrain: images/train\nval: images/val\ntest: images/heldout\nnames:\n')
        f.writelines(f'  {i}: "{c}"\n' for i, c in enumerate(CLASSES))
    for split in splits:
        count = [c for s, c in made if s == split]
        print(f'{split}: {len(count)} crops, {count.count(-1)} without a time signature; ' +
              ', '.join(f'{name} {count.count(i)}' for i, name in enumerate(CLASSES)))


if __name__ == '__main__':
    main()
