# Mezzo

**An AI metronome that reads sheet music.** Take a photo of a score or upload a PDF. Mezzo finds every measure, reads the time signatures and the tempo marking, and builds a click track that follows the piece, meter changes included. It also works as an ordinary metronome with tap tempo.

- Android app (Kotlin) for scanning, playback and editing the click track
- Spring Boot backend with a React admin console
- Python recognition service: three YOLOv8 detectors exported to ONNX, plus PaddleOCR for tempo text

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

For each page, the recognition server:

1. **Straightens the page.** It finds the skew angle and rotates the page. For single-staff parts it also crops to the music.
2. **Finds the measures.** For piano and other grand-staff scores, **SegDet** detects system measures (one box spans every staff in the system). For single-staff parts it uses **DxpDet**, a single-staff measure detector. Boxes are grouped into lines and read left to right.
3. **Reads time signatures.** **JP** looks for a time-signature glyph in each measure. It knows 15: 2/2, 3/2, 2/4, 3/4, 4/4, 5/4, 6/4, 3/8, 6/8, 7/8, 8/8, 9/8, 12/8, common time (C, clicked as 4/4) and cut time (¢, clicked as 2/2). A new time signature printed as a warning at the end of a line only takes effect on the next line.
4. **Reads the tempo.** PaddleOCR (PP-OCRv4) reads the text in the top half of the page. A tempo word (Andante, Allegro, …) or a metronome mark such as "♩ = 120" sets the BPM. Numbers outside 10–300 are ignored.

The backend turns that into the click track. A time signature stays in effect until the next one (4/4 if none is printed). The BPM comes from the metronome mark if there is one, otherwise from the lower end of the tempo word's range (60 if neither is printed). It carries over to the next pages. Runs of identical measures are merged into loops, and every measure can be edited in the app.

![A phone photo of a generated piano score (left) and what the recognizer sees (right): the page straightened, 18 measures boxed in green, the 3/4 time signature, and the tempo word](docs/detection_example.jpg)

## Models and training

All three detectors are Ultralytics YOLOv8 models, trained by Derick and exported to ONNX (opset 19). The numbers below come from the validation logs saved in each checkpoint.

| Model | Detects | Size, input | Training data | Epochs | Precision | Recall | mAP50 | mAP50-95 |
|---|---|---|---|---|---|---|---|---|
| **SegDet** | system measures, stave measures, staves | YOLOv8s, 960 px | ~800 typeset pages ([AudioLabs v2](https://github.com/apacha/OMR-Datasets)) | 97 (best at 67) | 0.990 | 0.998 | 0.995 | 0.891 |
| **DxpDet** | measures on single-staff pages | YOLOv8n, 960 px | ~140 handwritten pages ([MUSCIMA++](https://ufal.mff.cuni.cz/muscima)) | 69 | 0.998 | 0.999 | 0.995 | 0.751 |
| **JP** | time signatures, 15 classes | YOLOv8s, 320 px | ~570 measure crops, then ~30,000 generated ones ([`tools/training`](tools/training)) | 94, then 22 | 0.997 | 0.998 | 0.999 | 0.972 |
| PP-OCRv4 | text (tempo words, metronome marks) | det + rec + cls, ONNX | pretrained by PaddleOCR | – | – | – | – | – |

![Validation mAP50-95 per training epoch: SegDet reaches 0.891, the retrained JP 0.972 and DxpDet 0.751](docs/training_curves.png)

Validation scores this high mostly show that the validation pages look like the training pages. JP's validation crops, for example, are generated the same way as its training crops. That is why the whole pipeline is also tested end to end, including on generated pages it cannot have seen.

## Evaluation

Two test sets, both checked against the click track the app would actually play:

- **Real scores:** 18 scanned and photographed pages, checked by hand against the printed measure numbers and time signatures.
- **Synthetic scores:** 30 generated pieces (40 pages: 28 grand staff, 12 single staff), each as a clean scan and as a simulated phone photo (perspective, uneven light, blur, JPEG). The generator writes the exact answer for every measure. Run it yourself with [`tools/benchmark`](tools/benchmark).

| | Real pages | Synthetic scans | Synthetic phone photos |
|---|---|---|---|
| Pages with every measure found | **18 / 18** | **97.5%** (39/40) | **85%** (34/40) |
| … grand staff / single staff | – | 100% / 92% | 96% / 58% |
| First time signature right | **9 / 9** | **100%** (30/30) | **100%** (30/30) |
| Every measure's meter right (average per page) | – | 98% | 97% |
| Tempo word read | – | 96% (25/26) | 100% (26/26) |
| Metronome mark read (♩ = N) | – | 89% (25/28) | 96% (27/28) |
| BPM invented where none is printed | – | 0 of 12 pages | 0 of 12 pages |
| Time per page (Apple M5, CPU only) | 1.0 s | 0.9 s | 0.9 s |

JP was retrained in December 2026. Before that, it read 27 of the 60 first time signatures on the synthetic pages, and only 3 of the 36 in 2/2, 3/2, 9/8 and 6/4. It now reads all 60. The synthetic pages are drawn by the same engraving software as its new training data (different music, same symbols), so two harder checks matter more:

- **Real pages:** 13 of all 15 printed time signatures are right, up from 10, with no false ones in 451 measures.
- **A digit style it never trained on:** 1,239 of 1,241 generated measures are right.

Details are in [docs/EVALUATION.md](docs/EVALUATION.md).

## Known limitations and roadmap

- **Time signatures.** JP has no class for rarer meters such as 13/16 or 5/8, so it misses them or reads the closest one it knows. A digit cut off at the edge of a measure box can also be misread (a 3/8 as 8/8). Most of its training data is generated, so more real scans would help.
- **Single-staff phone photos.** Only 58% of these pages get every measure. DxpDet was trained on 140 handwritten pages, so more printed single-staff training data should help.
- **Repeats are not read.** Repeat signs, first/second endings and D.C./D.S. are not detected, so the click track plays the page once as written. Pickup measures count as full measures.
- **Tempo.** Only the first tempo marking on a page is used. Changes like rit. or a new tempo in the middle of a page are not followed, and the note value in a metronome mark (♩ or ♩.) is not read.
- **Timing.** Clicks are scheduled against absolute times so they don't drift. They are not sample-accurate audio scheduling.
- **Deployment.** The app talks plain HTTP to a server on your own network. A public deployment needs HTTPS.

## Development history

**Why Mezzo exists.** As a percussionist, I wanted a metronome that follows the piece, not just a fixed tempo. Mezzo grew out of an earlier assistive smart-glasses prototype and reuses its computer-vision work. It became its own project when I realized that existing sheet-music recognition was far too slow for live use, and too inaccurate to trust.

**Off-the-shelf OMR wasn't enough.** I first tested PlayScore. It didn't transcribe a single time signature correctly in my tests, and it was slow because it reads every note and rhythm. A metronome only needs the bars, the meter and the tempo. An open-source full OMR model I ran locally had the same problem: it was slow because it processed everything.

**So I trained my own detectors.** Rather than read the whole score, Mezzo uses three small YOLOv8 models (PyTorch): one for measures across a full system, one for single-staff measures, and one for time signatures. I picked YOLOv8 for its speed and its large ecosystem; YOLOv12 was too slow for my target. Training data came mostly from labeled datasets (MUSCIMA++, AudioLabs v2), and I annotated the rest myself. In my timing tests, this was about 70% faster than full OMR, and bug fixes along the way brought big further gains.

**Designed around how musicians actually play.** Drum parts are single-line, so a single-staff detector works there, but marimba and piano need the grand staff. That's why Mezzo has both modes. Tap tempo is there because it's what I've always reached for on a metronome.

**The hard parts.**
- **Staff detection** was a huge issue early on: grand staffs were read as single staffs, and lines of music went missing.
- **Turning tempo into clicks:** mapping tempo words to BPM ranges, and handling how time signatures change the beat.
- **Real phone photos:** I added preprocessing that corrects page orientation before detection.

The biggest decision was training dedicated models at all, because existing ones were far more complex than this problem needs.

**Deployment.** The Android app and backend ran on AWS from about late 2025 to February 2026, with a small group of testers.

**December 2026.** I moved the project to GitHub and built a synthetic benchmark with exact ground truth, which helped find and fix a detector-routing bug (exact measure counts are now 97.5% on scans). I then retrained the time-signature model on generated data: it now reads all 60 first time signatures in the benchmark, up from 27, and 13 of 15 on real pages, up from 10.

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

Mezzo is designed and owned by Derick Shu, including the detection models and the BPM and click-track logic.

Training data: [AudioLabs v2](https://github.com/apacha/OMR-Datasets) measure annotations and [MUSCIMA++](https://ufal.mff.cuni.cz/muscima) (CC BY-NC-SA 4.0). Built with [Ultralytics YOLOv8](https://github.com/ultralytics/ultralytics), [PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR) and, for the benchmark, [Verovio](https://www.verovio.org).

## License

[AGPL-3.0](LICENSE), the same license as Ultralytics YOLOv8, which the detectors were trained with. The training datasets have their own terms; MUSCIMA++ is for non-commercial use.
