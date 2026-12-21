# Evaluation

How well does Mezzo turn a page of sheet music into the right click track? Every number here measures the click track the app would actually play. It is not the detectors' own validation score. The scoring script applies the same rules as the backend: a time signature carries forward, 4/4 is used when none is printed, and the BPM comes from the metronome mark or the tempo word.

## Test sets

**Real pages.** 18 scanned and photographed pages of printed music (Bach, Beethoven and modern pieces). Some of them may be in SegDet's training data. The measure count on each page was checked by hand against the printed measure numbers, and the time signatures against the page.

**Synthetic pages.** `tools/benchmark/generate.py` writes 30 random pieces as MusicXML and engraves them with Verovio. That gives 40 pages: 28 grand staff (piano) and 12 single staff (flute, oboe, clarinet, violin, viola, cello). Each piece has a tempo word, a metronome mark, or both, and may change meter partway through. Every page exists twice: as a clean scan, and as a simulated phone photo with perspective, uneven lighting, blur, noise and JPEG compression. The generator records the exact time signature in effect for every measure, so there is no hand labelling. The meters are deliberately varied. First-page meters include 2/2, 3/2, 9/8 and 6/4 as often as 4/4, and 5/4 and 7/8 appear as mid-piece changes.

## Results

Synthetic pages, `python tools/benchmark/evaluate.py` (seed 7):

| | Scans | Phone photos |
|---|---|---|
| Pages with the exact measure count | 97.5% (39/40) | 85.0% (34/40) |
| grand staff | 100% (28/28) | 96.4% (27/28) |
| single staff | 91.7% (11/12) | 58.3% (7/12) |
| First time signature right | 100% (30/30) | 100% (30/30) |
| Measures with the right meter (sequence accuracy) | 98.2% | 97.1% |
| Tempo word read | 96.2% (25/26) | 100% (26/26) |
| Metronome mark read | 89.3% (25/28) | 96.4% (27/28) |
| BPM read on a page with no metronome mark | 0 / 12 | 0 / 12 |
| Average time per page | 0.9 s | 0.9 s |

Real pages: **18/18** pages with the exact measure count, **9/9** first time signatures right, and **13/15** of all printed time signatures right, with no false ones in 451 measures. Average 1.0 s per page.

Times were measured on an Apple M5 with ONNX Runtime, CPU only.

### Time signatures: before and after retraining

JP was retrained in December 2026. The first version learned from ~570 measure crops and knew 10 meters. The new one started from it and trained on ~30,000 generated crops with balanced meters, and also knows 2/4, 5/4, 7/8, C and ¢. Both versions were tested on the same pages with the same code.

First time signature on the synthetic pages, scans and photos together:

| Meter | Before | After |
|---|---|---|
| 4/4 | 12 / 12 | 12 / 12 |
| 3/4 | 4 / 4 | 4 / 4 |
| 3/8 | 6 / 6 | 6 / 6 |
| 6/8 | 2 / 2 | 2 / 2 |
| 2/2 | 0 / 10 | 10 / 10 |
| 3/2 | 1 / 10 | 10 / 10 |
| 9/8 | 1 / 10 | 10 / 10 |
| 6/4 | 1 / 6 | 6 / 6 |
| **All** | **27 / 60** | **60 / 60** |

Harder checks:

| | Before | After |
|---|---|---|
| Measures with the right meter, scans / photos | 38.6% / 39.7% | 98.2% / 97.1% |
| Real pages: all printed time signatures | 10 / 15 | 13 / 15 |
| Real pages: false time signatures | 1 | 0 |
| Generated measures in a digit style never used in training | 212 / 1241 | 1239 / 1241 |

How much to trust these numbers:

- **The synthetic pages flatter JP.** They are different music from its training data, but the same software draws both, with the same symbols. The real pages and the unseen digit style are the fairer tests.
- **The real pages guided the training data.** A first retraining got 12 of 15. Looking at its mistakes showed that single-staff crops needed more space around the staff, and that stacked finger numbers were being read as a meter. The training crops were changed to match, but the real pages themselves were never trained on.
- **15 time signatures is a small sample.** Seven of them come from one page that changes meter in almost every measure.

The two misses on real pages are a 3/8 whose top is cut off by the measure box (read as 8/8) and a 13/16, which JP has no class for (read as 3/8).

### Measures on single-staff photos

DxpDet finds every measure on 11 of 12 single-staff scans but only 7 of 12 single-staff photos. It was trained on ~140 handwritten MUSCIMA++ pages. Two things were tried and rejected: cropping to the staff lines, and padding the page with gray instead of black. Neither helped. Training on printed single-staff pages and photo-style augmentations is the likely fix.

## Other December 2026 fixes

The benchmark helped find a routing bug between the two measure detectors: each score type was being sent to the detector meant for the other one. Grand-staff pages now go to SegDet and single-staff pages to DxpDet, and tests cover it.

Tempo reading and speed also improved. Both columns were measured on scans on the same computer (2 CPU cores, no GPU), a different one from the results above:

| | Before | After |
|---|---|---|
| Tempo word read | 84.6% | 100% |
| Metronome mark read | 46.4% | 75.0% |
| Time per page | ~3.6 s | 1.7 s |

The tempo gains come from three changes. Every OCR line is now checked; stopping at the first line with a tempo word lost a "= 132" printed on a separate line. OCR runs at higher resolution. And "grave" no longer matches inside "engraved" ("marcia" was also misspelled, so it never matched). The speed-up comes from ONNX Runtime, which gives the same detections as OpenCV DNN in about half the time.

## Reproduce

```bash
.venv/bin/pip install verovio cairosvg fonttools brotli
.venv/bin/python tools/benchmark/install_fonts.py
.venv/bin/python tools/benchmark/generate.py --out bench_data --pieces 30 --seed 7
.venv/bin/python tools/benchmark/evaluate.py --data bench_data --save results.json
```

Different Verovio or font versions can move individual pages slightly.

To train JP again (`.venv-train` is a separate environment with `ultralytics` installed):

```bash
.venv-train/bin/pip install verovio cairosvg fonttools brotli onnx
.venv-train/bin/python tools/training/make_meter_crops.py --out data/meter_crops
.venv-train/bin/python tools/training/train_meter.py --data data/meter_crops/meter.yaml
```

That trains from the standard YOLOv8s weights. The released JP continued from the first version instead (`--weights`), in two rounds: 12 epochs, then 10 more on the improved crops with `--lr 0.0003`.

To compare two versions of JP, pass `--jp path/to/JP.onnx` to `evaluate.py`.
