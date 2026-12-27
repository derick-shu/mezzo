"""Score the recognition pipeline on a generated benchmark (see generate.py).

Runs the real recognition code (recognition/MainServer.py) on every page, applies the same
rules the backend uses to turn the result into a click track (time signature carries over,
4/4 when none is read, BPM from the metronome mark or tempo word), and compares the
per-measure meters with the ground truth.

Usage (from the repo root, after downloading the models into recognition/model and
recognition/onnxocr/models):
    python tools/benchmark/evaluate.py --data bench_data
"""
import argparse
import json
import os
import sys
import time

import cv2

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
NORM = {'C': '4/4', 'C|': '2/2'}                      # common time and cut time click like 4/4 and 2/2

def load_pipeline():
    os.chdir(os.path.join(ROOT, 'recognition'))  # models load from relative paths
    sys.path.insert(0, os.getcwd())
    import MainServer
    return MainServer.ImgProcess()


def click_track(pages):
    """Mirror backend ImageRecognitionConsumer: pages = [(tempo, bpm, grid, rests)] -> [meters per page]."""
    beat, note, out = 4, 4, []
    for tempo, bpm, grid, rests in pages:
        meters = []
        for line in sorted(grid, key=int):
            for col in sorted(grid[line], key=int):
                if grid[line][col]:
                    beat, note = map(int, grid[line][col].split('-'))
                meters += [f'{beat}/{note}'] * rests.get(line, {}).get(col, 1)  # a multi-measure rest is several measures
        out.append(meters)
    return out


def edit_distance(a, b):
    dp = list(range(len(b) + 1))
    for i in range(1, len(a) + 1):
        prev, dp[0] = dp[0], i
        for j in range(1, len(b) + 1):
            cur = dp[j]
            dp[j] = min(dp[j] + 1, dp[j - 1] + 1, prev + (a[i - 1] != b[j - 1]))
            prev = cur
    return dp[-1]


def summarize(recs):
    def pct(rs, key):
        rs = [r for r in rs if r[key] is not None]
        return f"{100 * sum(bool(r[key]) for r in rs) / len(rs):.1f}% ({sum(bool(r[key]) for r in rs)}/{len(rs)})" if rs else '-'
    groups = {'all pages': recs, 'grand staff': [r for r in recs if r['grand']], 'single staff': [r for r in recs if not r['grand']]}
    for name, rs in groups.items():
        if not rs:
            continue
        seq = sum(r['meter_accuracy'] for r in rs) / len(rs)
        print(f"  {name:13s} measure count exact {pct(rs, 'count_ok'):16s} meters right per measure {100 * seq:5.1f}%  "
              f"first time signature {pct(rs, 'first_ok'):14s} tempo word {pct(rs, 'tempo_ok'):14s} metronome mark {pct(rs, 'bpm_ok'):14s} "
              f"BPM read where none is printed: {sum(r['invented_bpm'] for r in rs)}")


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--data', default='bench_data', help='folder made by generate.py')
    ap.add_argument('--variants', default='scan,photo')
    ap.add_argument('--jp', help='time-signature model to use instead of recognition/model/JP.onnx, to compare versions')
    ap.add_argument('--save', help='write per-page results to this JSON file')
    args = ap.parse_args()
    data = os.path.abspath(args.data)
    jp = os.path.abspath(args.jp) if args.jp else None
    save = os.path.abspath(args.save) if args.save else None
    manifest = json.load(open(os.path.join(data, 'manifest.json')))
    jt = load_pipeline()
    if jp:
        jt.JPDet.LoadModel(jp)
    pieces = {}
    for m in manifest:
        pieces.setdefault(m['piece'], []).append(m)
    saved = {}
    for variant in args.variants.split(','):
        recs, times = [], []
        for _, pages in sorted(pieces.items()):
            pages.sort(key=lambda m: m['page'])
            results = []
            for m in pages:
                img = cv2.imread(os.path.join(data, f"{m['id']}_{variant}.{'png' if variant == 'scan' else 'jpg'}"))
                t = time.perf_counter()
                res, _ = jt.RunTool(img, single_staff=not m['grand'])
                times.append(time.perf_counter() - t)
                grid = {int(k): {int(c): v for c, v in row.items()} for k, row in res['beat'].items()}
                results.append((res['velocity'], res['bpm'], grid, res['rests']))
            for m, meters, (tempo, bpm, _, _) in zip(pages, click_track(results), results):
                gt = [NORM.get(x, x) for x in m['meters']]
                first_page = m['page'] == 1
                recs.append(dict(
                    id=m['id'], gt_first=gt[0], read_first=meters[0] if meters else None,
                    grand=m['grand'], count_ok=len(meters) == len(gt),
                    meter_accuracy=max(0.0, 1 - edit_distance(meters, gt) / max(1, len(gt))),
                    first_ok=(meters[:1] == gt[:1]) if first_page else None,
                    tempo_ok=(tempo == (m['word'] or '').lower()) if first_page and m['word'] else None,
                    bpm_ok=(bpm == m['bpm']) if first_page and m['bpm'] else None,
                    invented_bpm=bool(bpm) and not (first_page and m['bpm'])))
        print(f"== {variant} ({len(recs)} pages, {sum(times) / len(times):.2f} s per page)")
        summarize(recs)
        saved[variant] = recs
    if save:
        json.dump(saved, open(save, 'w'), indent=1)


if __name__ == '__main__':
    main()
