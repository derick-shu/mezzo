# Evaluation

How well does Mezzo turn a page of sheet music into the right click track? Every number here measures the click track the app would actually play. It is not the detectors' own validation score. The scoring script applies the same rules as the backend: a time signature carries forward, 4/4 is used when none is printed, and the BPM comes from the metronome mark or the tempo word.

## Test sets

**Real pages.** 18 scanned pages from a sample folder named AudioLabs, so some of these pages may be in SegDet's training data. The measure count on each page was checked by hand against the printed measure numbers, and the time signatures against the page.

**Synthetic pages.** `tools/benchmark/generate.py` writes 30 random pieces as MusicXML and engraves them with Verovio. That gives 40 pages: 28 grand staff (piano) and 12 single staff (flute, oboe, clarinet, violin, viola, cello). Each piece has a tempo word, a metronome mark, or both, and may change meter partway through. Every page exists twice: as a clean scan, and as a simulated phone photo with perspective, uneven lighting, blur, noise and JPEG compression. The generator records the exact time signature in effect for every measure, so there is no hand labelling. The meters are deliberately varied. First-page meters include 2/2, 3/2, 9/8 and 6/4 as often as 4/4, and 5/4 and 7/8 appear as mid-piece changes.

## Results

Synthetic pages, `python tools/benchmark/evaluate.py` (seed 7):

| | Scans | Phone photos |
|---|---|---|
| Pages with the exact measure count | 97.5% (39/40) | 85.0% (34/40) |
| grand staff | 100% (28/28) | 96.4% (27/28) |
| single staff | 91.7% (11/12) | 58.3% (7/12) |
| First time signature right | 43.3% (13/30) | 46.7% (14/30) |
| Measures with the right meter (sequence accuracy) | 36.7% | 39.7% |
| Tempo word read | 100% (26/26) | 96.2% (25/26) |
| Metronome mark read | 75.0% (21/28) | 85.7% (24/28) |
| BPM read on a page with no metronome mark | 0 / 12 | 0 / 12 |
| Average time per page | 1.71 s | 1.71 s |

Real pages: **18/18** pages with the exact measure count, **8/8** first time signatures right, and 1 false time signature in 235 measures. Average 1.73 s per page.

Times were measured on 2 CPU cores with no GPU, using ONNX Runtime.

### Time signatures by meter

First time signature on the synthetic pages, scans and photos together:

| Meter | Right |
|---|---|
| 4/4 | 12 / 12 |
| 3/4 | 4 / 4 |
| 3/8 | 6 / 6 |
| 6/8 | 2 / 2 |
| 2/2 | 0 / 10 |
| 3/2 | 1 / 10 |
| 9/8 | 1 / 10 |
| 6/4 | 1 / 6 |

JP is reliable on common meters (24/24 here, 8/8 on the real pages) and nearly blind to 2/2, 3/2, 9/8 and 6/4. Most of those are missed entirely, so the click track falls back to 4/4. Some are confused: 2/2 and 9/8 read as 3/8, 6/4 as 3/4. These classes were most likely rare in its ~570 training crops. The model also has no class for 2/4, 5/4, 7/8, or the C and ¢ symbols. Because a missed meter carries forward to the following measures, the per-measure sequence accuracy (37–40%) is much lower than the measure counts.

**Fix:** retrain JP on rendered measure crops with balanced classes (the generator already produces exact labels), and add 2/4, 5/4, 7/8, C and ¢.

### Measures on single-staff photos

DxpDet finds every measure on 11 of 12 single-staff scans but only 7 of 12 single-staff photos. It was trained on ~140 handwritten MUSCIMA++ pages. Two things were tried and rejected: cropping to the staff lines, and padding the page with gray instead of black. Neither helped. Training on printed single-staff pages and photo-style augmentations is the likely fix.

## Before and after the December 2026 fixes

On the same 40 synthetic pages, the code before these fixes got the measure count right on **0 pages** (scans and photos alike), and about 2% of measures had the right meter. The cause was the detector routing being inverted: grand-staff pages went to the single-staff detector, and single-staff pages to the system detector. Other fixes that show up in the numbers:

| | Before | After (scans) |
|---|---|---|
| Pages with the exact measure count | 0% | 97.5% |
| Tempo word read | 84.6% | 100% |
| Metronome mark read | 46.4% | 75.0% |
| Time per page | ~3.6 s | 1.7 s |

The tempo gains come from three changes. Every OCR line is now checked; the old code stopped at the first line with a tempo word, which lost a "= 132" printed on a separate line. OCR runs at higher resolution. And "grave" no longer matches inside "engraved" ("marcia" was also misspelled, so it never matched). The speed-up comes from ONNX Runtime, which gives the same detections as OpenCV DNN in about half the time.

## Reproduce

```bash
.venv/bin/pip install verovio cairosvg fonttools brotli
.venv/bin/python tools/benchmark/install_fonts.py
.venv/bin/python tools/benchmark/generate.py --out bench_data --pieces 30 --seed 7
.venv/bin/python tools/benchmark/evaluate.py --data bench_data --save results.json
```

Different Verovio or font versions can move individual pages slightly.
