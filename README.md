# Mezzo

Mezzo reads sheet music from a photo or PDF and builds a click track that follows meter and tempo changes. You can also use it as a regular metronome with tap tempo.

- Kotlin Android app for scanning scores, playing clicks, and editing bars
- Spring Boot backend paired with a React admin page
- Python service running three ONNX detectors plus OCR for tempo text

<p align="center"><img src="docs/scan-demo.gif" width="800" alt="Mezzo web demo: a piano score is read, its measures and time signatures are boxed, and the click track plays"></p>

<p align="center"><img src="docs/demo.gif" width="250" alt="Mezzo app: score library, metronome, and a score's measure-by-measure click track"></p>

## How it works

```mermaid
flowchart LR
    app["Android app"] -- "score pages" --> api["Backend<br/>Spring Boot"]
    api -- "score id, via Redis" --> worker["Recognition worker<br/>(in the backend)"]
    worker -- "one page at a time" --> rec["Recognition server<br/>Flask + ONNX"]
    rec -- "measures, time signatures, tempo" --> worker
    worker -- "click track" --> db[("MariaDB")]
    api -- "click track to play" --> app
    console["Admin console<br/>React"] --> api
```

For each page, the recognition server runs four steps:

1. Rotate the page based on its skew angle.
2. Detect measures and group them into lines from left to right, using SegDet on piano and other grand-staff scores (one box per system across all staves) or DxpDet on single-staff parts.
3. Run JP inside each measure to look for 15 time signatures: 2/2, 3/2, 2/4, 3/4, 4/4, 5/4, 6/4, 3/8, 6/8, 7/8, 8/8, 9/8, 12/8, common time (C, clicked as 4/4), and cut time (¢, clicked as 2/2). If a new signature shows up as a warning at the end of a line, it kicks in on the next line.
4. Scan the top half of the page with PaddleOCR (PP-OCRv4) for a tempo word (Andante, Allegro, …) or a metronome mark like "♩ = 120", ignoring numbers outside 10–300.
From there, the backend builds the click track. A time signature holds until the next one (4/4 if none is printed). BPM comes from the metronome mark if present, otherwise the lower end of the tempo word's range (or 60 if neither is printed), and carries onto the following pages. Identical runs of measures get merged into loops, and you can edit any measure in the app.

![A phone photo of a generated piano score (left) and what the recognizer sees (right): the page straightened, 18 measures boxed in green, the 3/4 time signature, and the tempo word](docs/detection_example.jpg)

## Models and training

All three detectors are Ultralytics YOLOv8 models, trained and exported to ONNX (opset 19). The numbers below come from the validation logs saved in each checkpoint.

| Model | Detects | Size, input | Training data | Epochs | Precision | Recall | mAP50 | mAP50-95 |
|---|---|---|---|---|---|---|---|---|
| **SegDet** | system measures, stave measures, staves | YOLOv8s, 960 px | ~800 typeset pages ([AudioLabs v2](https://github.com/apacha/OMR-Datasets)) | 97 (best at 67) | 0.990 | 0.998 | 0.995 | 0.891 |
| **DxpDet** | measures on single-staff pages | YOLOv8n, 960 px | ~140 handwritten pages ([MUSCIMA++](https://ufal.mff.cuni.cz/muscima)), then ~3,000 generated ones | 69, then 12 | 1.000 | 1.000 | 1.000 | 0.994 |
| **JP** | time signatures, 15 classes | YOLOv8s, 320 px | ~570 measure crops, then ~30,000 generated ones ([`tools/training`](tools/training)) | 94, then 22 | 0.997 | 0.998 | 0.999 | 0.972 |
| PP-OCRv4 | text (tempo words, metronome marks) | det + rec + cls, ONNX | pretrained by PaddleOCR | – | – | – | – | – |

![Validation mAP50-95 per training epoch: SegDet reaches 0.891, the retrained JP 0.972 and the retrained DxpDet 0.994](docs/training_curves.png)

These numbers are from validation data that looks a lot like the training set (JP's crops come from the same generator), so the real test is the end-to-end eval below on real scans and fonts it hasn't seen.

## Evaluation

Two test sets, both checked against the click track the app would actually play:
- **Real scores:** 18 scanned and photographed real pages, checked by hand against the printed bar numbers and time signatures.
- **Synthetic scores:** 30 generated pieces (40 pages: 28 grand staff, 12 single staff), each saved as a clean scan and a fake phone photo (perspective, uneven light, blur, JPEG). Run it yourself with [`tools/benchmark`](tools/benchmark).

| | Real pages | Synthetic scans | Synthetic phone photos |
|---|---|---|---|
| Pages with every measure found | **18 / 18** | **100%** (40/40) | **97.5%** (39/40) |
| … grand staff / single staff | – | 100% / 100% | 96% / 100% |
| First time signature right | **9 / 9** | **100%** (30/30) | **100%** (30/30) |
| Every measure's meter right (average per page) | – | 100% | 99.8% |
| Tempo word read | – | 96% (25/26) | 100% (26/26) |
| Metronome mark read (♩ = N) | – | 89% (25/28) | 96% (27/28) |
| BPM invented where none is printed | – | 0 of 12 pages | 0 of 12 pages |
| Time per page (Apple M5, CPU only) | 1.0 s | 0.9 s | 0.9 s |

Since the synthetic pages use the same engraving software as JP's training data (different music, same symbols), these two checks say more:
- **Real pages:** 13 of 15 printed time signatures are right, with zero false ones across 451 measures.
- **A digit style it never trained on:** 1,239 of 1,241 generated measures are right.

Details are in [docs/EVALUATION.md](docs/EVALUATION.md).

## Known limitations and roadmap

- **Time signatures.** JP doesn't have classes for rarer meters like 13/16 or 5/8, so it skips them or picks the closest one it knows. A digit clipped by the edge of a measure box can also get misread (like 3/8 turning into 8/8), and more real scans would help since most of its training data is generated.
- **Single-staff parts.** Every test photo gets every measure, but only 7 of 11 real printed parts do. DxpDet was trained mostly on generated pages, so adding real printed single-staff data should help.
- **Repeats are not read.** Repeat signs, first/second endings, and D.C./D.S. aren't detected yet, so the click track just plays straight through once as written, and pickup measures count as full bars.
- **Tempo.** Only the first tempo marking on a page counts. Mid-page changes like rit. or a new tempo aren't followed, and the note value on metronome marks (♩ or ♩.) isn't read.
- **Timing.** Clicks schedule against absolute times so they don't drift, though it's not sample-accurate audio scheduling.
- **Deployment.** Right now the app talks plain HTTP to a server on your own network, so hosting it publicly needs HTTPS.

## Development history

**Why Mezzo exists.** As a percussionist, I wanted a metronome that follows the piece, no matter the changes in meter. Mezzo grew out of an earlier assistive smart-glasses prototype and reuses its computer-vision work. It became its own project when I realized that existing sheet-music recognition was far too slow for live use, and too inaccurate to trust.

**Off-the-shelf OMR wasn't enough.** I first tested PlayScore 2. It didn't transcribe a single time signature correctly in my tests, and it was slow because it reads every note and rhythm. A metronome only needs the bars, the meter and the tempo. An open-source full OMR model I ran locally had the same problem: it was slow because it processed everything.

**Trained with my own detectors.** Rather than read the whole score, Mezzo uses three small YOLOv8 models (PyTorch): one for measures across a full system, one for single-staff measures, and one for time signatures. I picked YOLOv8 for its speed and its large ecosystem; YOLOv12 was too slow for my target. Training data came mostly from labeled datasets (MUSCIMA++, AudioLabs v2), and I annotated the rest myself. In my timing tests, this was about 70% faster than full OMR, and bug fixes along the way brought big further gains.

**Designed around how musicians actually play.** Drum parts are single-line, so a single-staff detector works there, but marimba and piano need the grand staff. That's why Mezzo has both modes. Tap tempo is there because it's what I've always used on a metronome.

**The hard parts.**
- **Staff detection** was a huge issue early on: grand staffs were read as single staffs, and lines of music went missing.
- **Turning tempo into clicks:** mapping tempo words to BPM ranges, and handling how time signatures change the beat.
- **Real phone photos:** I added preprocessing that corrects page orientation before detection.

The biggest decision was training dedicated models at all, because existing ones were far more complex than this problem needs.

**Deployment.** The Android app and backend ran on AWS from about late 2025 to February 2026 with a small group of testers. In December I moved the project to GitHub and built a synthetic benchmark with exact ground truth, which helped find and fix a detector-routing bug. I also retrained JP on generated meter crops to cover harder time signatures better.

## Run it locally

You need Docker Desktop (running), Java 17 or newer, and Python 3.10–3.13. Then:

```bash
git clone https://github.com/derick-shu/mezzo.git
cd mezzo
bash deployment/local/setup.sh
```

The script downloads the models from this repo's Releases page and builds the backend. It starts MariaDB, Redis and Nginx in Docker, starts the recognition server and the backend, and then uploads a sample score end to end. The first run takes a few minutes. Afterwards:

| What | Where |
|---|---|
| Admin console | http://localhost:18081 (user `admin`, password is `LOCAL_ADMIN_PASSWORD` in `deployment/local/.env`) |
| Backend API | http://localhost:18080/api |
| Recognition server | http://localhost:6000/health |
| Logs | `deployment/local/.runtime/logs/` |

To stop everything, run `bash deployment/local/stop.sh`. Your data is kept. `setup.sh` is safe to run again.

**Only the recognition server** (no Docker or Java):

```bash
python3 -m venv .venv && .venv/bin/pip install -r recognition/requirements.txt
cd recognition && ../.venv/bin/python MainServer.py            # serves on 127.0.0.1:6000
# in a second terminal, from the repo root:
.venv/bin/python recognition/Test.py recognition/samples/grand-staff-piano.png dual
```

**Web demo:** upload a score in the browser, see the measures and time signatures it finds, and play the click track. It needs only Python, and downloads the models on the first run:

```bash
python3 -m venv .venv && .venv/bin/pip install -r recognition/requirements.txt -r demo/requirements.txt
.venv/bin/python demo/app.py                                   # opens on http://127.0.0.1:7860
```

**Android app:** open `android/` in Android Studio and run it on an emulator. It talks to the local backend at `http://10.0.2.2:18080/api/`. For a phone on the same Wi-Fi network, run `./gradlew installDebug -PapiBaseUrl=http://<your computer's IP>:18080/api/`.

## Tests

```bash
.venv/bin/pip install pytest && (cd recognition && ../.venv/bin/python -m pytest tests)   # recognition, 16 tests
(cd demo && ../.venv/bin/python -m pytest)                                                # web demo, 6 tests
(cd backend && ./mvnw test -Dtest='MusicAccessTest,FileNamesTest')                         # backend unit tests
(cd backend/web && npm ci && npm test)                                                    # admin console
```

To run the benchmark:

```bash
.venv/bin/pip install verovio cairosvg fonttools brotli
.venv/bin/python tools/benchmark/install_fonts.py
.venv/bin/python tools/benchmark/generate.py --out bench_data
.venv/bin/python tools/benchmark/evaluate.py --data bench_data
```

## Repository layout

```
android/            Android app (Kotlin): upload, playback, metronome, click-track editor
backend/            Spring Boot API, recognition worker, SQL schema
backend/web/        React admin console (built into backend/src/main/resources/static/console)
recognition/        Flask recognition server: detectors, OCR, page straightening
demo/               Web demo (Gradio): recognition and click track in the browser
deployment/local/   One-command local setup (Docker Compose for MariaDB, Redis, Nginx)
tools/benchmark/    Synthetic score generator and end-to-end evaluation
tools/training/     Training-data generator and training script for JP
docs/               Images for this README and evaluation details
```

## Tech stack

**Android:** Kotlin, Retrofit, OkHttp, SoundPool · **Backend:** Java 17, Spring Boot 3.5, Spring Security (JWT), JPA/Hibernate, MariaDB, Redis (Redisson), PDFBox · **Admin console:** React, Vite · **Recognition:** Python, Flask, ONNX Runtime, OpenCV, Ultralytics YOLOv8, PaddleOCR (PP-OCRv4)

## Credits

I designed and built Mezzo, covering the detectors as well as the BPM and click-track logic. So far, Claude has only helped with security and bug fixes.

Training data: [AudioLabs v2](https://github.com/apacha/OMR-Datasets) measure annotations and [MUSCIMA++](https://ufal.mff.cuni.cz/muscima) (CC BY-NC-SA 4.0). Built with [Ultralytics YOLOv8](https://github.com/ultralytics/ultralytics), [PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR) and, for the benchmark, [Verovio](https://www.verovio.org).

## License

[AGPL-3.0](LICENSE), the same license as Ultralytics YOLOv8, which the detectors were trained with. The training datasets have their own terms; MUSCIMA++ is for non-commercial use.
