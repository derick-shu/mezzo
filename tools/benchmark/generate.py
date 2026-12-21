"""Generate a synthetic sheet-music benchmark with exact ground truth.

Usage: python tools/benchmark/generate.py --out bench_data --pieces 30 --seed 7
Needs: pip install verovio cairosvg opencv-python-headless numpy fonttools brotli,
then python tools/benchmark/install_fonts.py once (so metronome marks render).

Each piece is written as MusicXML, rendered with Verovio, rasterized with cairosvg,
and optionally distorted to look like a phone photo. Ground truth per page:
the time signature in effect for every measure, the tempo word and metronome BPM.
"""
import json, math, os, random, re, sys
import cairosvg, cv2, numpy as np, verovio

from mac_fonts import load_music_fonts_on_mac

import argparse
ap = argparse.ArgumentParser(description=__doc__)
ap.add_argument('--out', default='bench_data', help='output folder')
ap.add_argument('--pieces', type=int, default=30, help='number of pieces to generate')
ap.add_argument('--seed', type=int, default=7)
args = ap.parse_args()
OUT, N_PIECES, SEED = args.out, args.pieces, args.seed
random.seed(SEED); np.random.seed(SEED)

IN_VOCAB = ['3/4', '4/4', '6/8', '2/2', '3/8', '12/8', '9/8', '3/2', '6/4']  # used in every piece (8/8 is rare in print)
OUT_VOCAB = ['2/4', 'C', 'C|', '5/4', '7/8']                                  # mixed into 1 piece in 4
TEMPO_WORDS = ['Allegro', 'Andante', 'Adagio', 'Moderato', 'Presto', 'Allegretto', 'Largo', 'Vivace', 'Lento', 'Andantino']
TYPES = {1: ('16th', 0), 2: ('eighth', 0), 3: ('eighth', 1), 4: ('quarter', 0), 6: ('quarter', 1),
         8: ('half', 0), 12: ('half', 1), 16: ('whole', 0)}
STEPS = ['C', 'D', 'E', 'F', 'G', 'A', 'B']


def meter_len(m):
    """Length of one measure in divisions (4 divisions per quarter note)."""
    if m == 'C': m = '4/4'
    if m == 'C|': m = '2/2'
    b, t = map(int, m.split('/'))
    return b * 16 // t


def fill(total, beat_unit):
    """Random durations (in divisions) that exactly fill a measure."""
    out, left = [], total
    choices = [2, 4, 4, 2, 6, 8] if beat_unit != 8 else [2, 2, 4, 6, 1]
    while left > 0:
        opts = [d for d in choices if d <= left]
        d = random.choice(opts) if opts else left
        while d not in TYPES:  # fall back to a representable value
            d -= 1
        out.append(d); left -= d
    return out


def note_xml(dur, staff, clef_low, voice=1, rest=False):
    typ, dots = TYPES[dur]
    dot = '<dot/>' * dots
    st = f'<staff>{staff}</staff>' if staff else ''
    if rest:
        return f'<note><rest/><duration>{dur}</duration><voice>{voice}</voice><type>{typ}</type>{dot}{st}</note>'
    idx = random.randint(0, 9)
    step = STEPS[(idx + (0 if not clef_low else 3)) % 7]
    octave = (4 if not clef_low else 2) + (idx + (0 if not clef_low else 3)) // 7
    return (f'<note><pitch><step>{step}</step><octave>{octave}</octave></pitch><duration>{dur}</duration>'
            f'<voice>{voice}</voice><type>{typ}</type>{dot}{st}</note>')


def time_xml(m):
    if m == 'C': return '<time symbol="common"><beats>4</beats><beat-type>4</beat-type></time>'
    if m == 'C|': return '<time symbol="cut"><beats>2</beats><beat-type>2</beat-type></time>'
    b, t = m.split('/')
    return f'<time><beats>{b}</beats><beat-type>{t}</beat-type></time>'


def make_piece(i):
    grand = random.random() < 0.5
    n_meas = random.randint(14, 40)
    pool = IN_VOCAB if random.random() < 0.75 else IN_VOCAB + OUT_VOCAB
    meters = [random.choice(pool)]
    # 40% of pieces change meter once or twice
    changes = sorted(random.sample(range(2, n_meas), k=random.choice([0, 0, 0, 1, 1, 2]))) if n_meas > 4 else []
    per_measure, cur = [], meters[0]
    change_at = {}
    for mno in range(1, n_meas + 1):
        if mno in changes:
            new = random.choice([m for m in pool if m != cur]); change_at[mno] = new; cur = new
        per_measure.append(cur)
    word = random.choice(TEMPO_WORDS + [None]) if random.random() < 0.85 else None
    bpm = random.choice([None, None] + list(range(48, 181, 4)))
    if word is None and bpm is None: bpm = random.choice(range(60, 161, 4))
    instrument = 'Piano' if grand else random.choice(['Violin', 'Flute', 'Oboe', 'Clarinet in Bb', 'Viola', 'Cello'])
    low = instrument in ('Cello',)
    parts = []
    for mno, m in enumerate(per_measure, 1):
        x = [f'<measure number="{mno}">']
        if mno == 1 or mno in change_at:
            attrs = ''
            if mno == 1:
                attrs += '<divisions>4</divisions><key><fifths>%d</fifths></key>' % random.randint(-3, 3)
            attrs += time_xml(m)
            if mno == 1:
                if grand:
                    attrs += '<staves>2</staves><clef number="1"><sign>G</sign><line>2</line></clef><clef number="2"><sign>F</sign><line>4</line></clef>'
                elif instrument == 'Viola':
                    attrs += '<clef><sign>C</sign><line>3</line></clef>'
                elif low:
                    attrs += '<clef><sign>F</sign><line>4</line></clef>'
                else:
                    attrs += '<clef><sign>G</sign><line>2</line></clef>'
            x.append(f'<attributes>{attrs}</attributes>')
        if mno == 1 and (word or bpm):
            dt = ''
            if word: dt += f'<direction-type><words font-weight="bold">{word}</words></direction-type>'
            if bpm: dt += f'<direction-type><metronome><beat-unit>quarter</beat-unit><per-minute>{bpm}</per-minute></metronome></direction-type>'
            snd = f'<sound tempo="{bpm}"/>' if bpm else ''
            x.append(f'<direction placement="above">{dt}{snd}</direction>')
        total = meter_len(m); unit = 8 if m.endswith('/8') else 4
        for d in fill(total, unit):
            x.append(note_xml(d, 1 if grand else 0, low, rest=random.random() < 0.08))
        if grand:
            x.append(f'<backup><duration>{total}</duration></backup>')
            for d in fill(total, unit):
                x.append(note_xml(d, 2, True, voice=5, rest=random.random() < 0.08))
        x.append('</measure>')
        parts.append(''.join(x))
    title = f'Study No. {i + 1}'
    xml = ('<?xml version="1.0" encoding="UTF-8"?><score-partwise version="3.1">'
           f'<work><work-title>{title}</work-title></work><identification><creator type="composer">Benchmark</creator></identification>'
           f'<part-list><score-part id="P1"><part-name>{instrument}</part-name></score-part></part-list>'
           f'<part id="P1">{"".join(parts)}</part></score-partwise>')
    return xml, dict(grand=grand, instrument=instrument, meters=per_measure, word=word, bpm=bpm, title=title)


def photo(img, rng):
    """Make a clean render look like a phone photo of a page."""
    h, w = img.shape[:2]
    pad = int(0.06 * w)
    bg = np.full((h + 2 * pad, w + 2 * pad, 3), rng.integers(60, 140), np.uint8)
    bg[pad:pad + h, pad:pad + w] = img
    H, W = bg.shape[:2]
    j = lambda s: rng.uniform(-s, s)
    src = np.float32([[pad, pad], [pad + w, pad], [pad + w, pad + h], [pad, pad + h]])
    d = 0.03 * w
    dst = src + np.float32([[j(d), j(d)], [j(d), j(d)], [j(d), j(d)], [j(d), j(d)]])
    M = cv2.getPerspectiveTransform(src, dst)
    out = cv2.warpPerspective(bg, M, (W, H), borderValue=(90, 90, 90))
    ang = rng.uniform(-3, 3)
    R = cv2.getRotationMatrix2D((W / 2, H / 2), ang, 1.0)
    out = cv2.warpAffine(out, R, (W, H), borderValue=(90, 90, 90))
    # uneven lighting: a soft linear shadow across the page
    gx = np.linspace(rng.uniform(0.7, 1.0), rng.uniform(0.85, 1.05), W)[None, :, None]
    gy = np.linspace(rng.uniform(0.8, 1.0), rng.uniform(0.9, 1.05), H)[:, None, None]
    out = np.clip(out.astype(np.float32) * gx * gy, 0, 255).astype(np.uint8)
    out = cv2.GaussianBlur(out, (0, 0), rng.uniform(0.6, 1.6))
    noise = rng.normal(0, rng.uniform(2, 6), out.shape).astype(np.float32)
    out = np.clip(out.astype(np.float32) + noise, 0, 255).astype(np.uint8)
    q = int(rng.integers(55, 85))
    ok, enc = cv2.imencode('.jpg', out, [cv2.IMWRITE_JPEG_QUALITY, q])
    return cv2.imdecode(enc, cv2.IMREAD_COLOR)


def main():
    load_music_fonts_on_mac()
    os.makedirs(OUT, exist_ok=True)
    tk = verovio.toolkit()
    rng = np.random.default_rng(SEED)
    manifest = []
    for i in range(N_PIECES):
        xml, meta = make_piece(i)
        tk.setOptions({'pageWidth': 2100, 'pageHeight': 2970, 'scale': 45, 'adjustPageHeight': False,
                       'footer': 'none', 'breaks': 'auto', 'spacingSystem': 12})
        if not tk.loadData(xml):
            print('load failed', i); continue
        n_pages = tk.getPageCount()
        start = 0
        for p in range(1, n_pages + 1):
            svg = tk.renderToSVG(p)
            n_here = len(re.findall(r'class="measure"', svg))
            meters = meta['meters'][start:start + n_here]
            prev = meta['meters'][start - 1] if start > 0 else None
            start += n_here
            png = cairosvg.svg2png(bytestring=svg.encode(), output_width=1654, background_color='white')
            img = cv2.imdecode(np.frombuffer(png, np.uint8), cv2.IMREAD_COLOR)
            base = f'p{i + 1:02d}_{p}'
            cv2.imwrite(f'{OUT}/{base}_scan.png', img)
            cv2.imwrite(f'{OUT}/{base}_photo.jpg', photo(img, rng))
            manifest.append(dict(id=base, piece=i + 1, page=p, pages=n_pages, measures=n_here, meters=meters,
                                 meter_in_from_prev=prev, word=meta['word'] if p == 1 else None,
                                 bpm=meta['bpm'] if p == 1 else None, grand=meta['grand'], instrument=meta['instrument']))
        if start != len(meta['meters']):
            print('WARNING measure count mismatch', i, start, len(meta['meters']))
    json.dump(manifest, open(f'{OUT}/manifest.json', 'w'), indent=1)
    print(f'{len(manifest)} pages from {N_PIECES} pieces')


if __name__ == '__main__':
    main()
