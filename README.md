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
3. **Reads time signatures.** **JP** looks for a time-signature glyph in each measure. It knows 10 meters: 2/2, 3/2, 3/4, 4/4, 6/4, 3/8, 6/8, 8/8, 9/8 and 12/8.
4. **Reads the tempo.** PaddleOCR (PP-OCRv4) reads the text in the top half of the page. A tempo word (Andante, Allegro, …) or a metronome mark such as "♩ = 120" sets the BPM. Numbers outside 10–300 are ignored.

The backend turns that into the click track. A time signature stays in effect until the next one (4/4 if none is printed). The BPM comes from the metronome mark if there is one, otherwise from the lower end of the tempo word's range (60 if neither is printed). It carries over to the next pages. Runs of identical measures are merged into loops, and every measure can be edited in the app.

![A phone photo of a generated piano score (left) and what the recognizer sees (right): the page straightened, 18 measures boxed in green, the 3/4 time signature, and the tempo word](docs/detection_example.jpg)

## Models and training

All three detectors are Ultralytics YOLOv8 models, trained by Derick and exported to ONNX (opset 19). The numbers below come from the validation logs saved in each checkpoint.

| Model | Detects | Size, input | Training data | Epochs | Precision | Recall | mAP50 | mAP50-95 |
|---|---|---|---|---|---|---|---|---|
| **SegDet** | system measures, stave measures, staves | YOLOv8s, 960 px | ~800 typeset pages ([AudioLabs v2](https://github.com/apacha/OMR-Datasets)) | 97 (best at 67) | 0.990 | 0.998 | 0.995 | 0.891 |
| **DxpDet** | measures on single-staff pages | YOLOv8n, 960 px | ~140 handwritten pages ([MUSCIMA++](https://ufal.mff.cuni.cz/muscima)) | 69 | 0.998 | 0.999 | 0.995 | 0.751 |
| **JP** | time signatures, 10 classes | YOLOv8s, 320 px | ~570 measure crops | 94 | 0.994 | 1.000 | 0.995 | 0.995 |
| PP-OCRv4 | text (tempo words, metronome marks) | det + rec + cls, ONNX | pretrained by PaddleOCR | – | – | – | – | – |

![Validation mAP50-95 per training epoch for the three detectors](docs/training_curves.png)

Validation scores this high mostly show that the validation pages look like the training pages. JP's near-perfect score especially looks like overlap between its training and validation crops. That is why the whole pipeline is also tested end to end, including on generated pages it cannot have seen.

## Evaluation

Two test sets, both checked against the click track the app would actually play:

- **Real scores:** 18 scanned pages, checked by hand against the printed measure numbers.
- **Synthetic scores:** 30 generated pieces (40 pages: 28 grand staff, 12 single staff), each as a clean scan and as a simulated phone photo (perspective, uneven light, blur, JPEG). The generator writes the exact answer for every measure. Run it yourself with [`tools/benchmark`](tools/benchmark).

| | Real pages | Synthetic scans | Synthetic phone photos |
|---|---|---|---|
| Pages with every measure found | **18 / 18** | **97.5%** (39/40) | **85%** (34/40) |
| … grand staff / single staff | – | 100% / 92% | 96% / 58% |
| First time signature right | **8 / 8** | 43% (13/30) | 47% (14/30) |
| Tempo word read | – | 100% (26/26) | 96% (25/26) |
| Metronome mark read (♩ = N) | – | 75% (21/28) | 86% (24/28) |
| BPM invented where none is printed | – | 0 of 12 pages | 0 of 12 pages |
| Time per page (2 CPU cores, no GPU) | 1.7 s | 1.7 s | 1.7 s |

JP reads common meters reliably: every 4/4, 3/4, 3/8 and 6/8 on the synthetic pages (24/24), and all 8 on the real pages, with 1 false time signature in 235 measures. It gets only 3 of 36 2/2, 3/2, 9/8 and 6/4 signatures, which the synthetic set deliberately over-represents. Details are in [docs/EVALUATION.md](docs/EVALUATION.md).

## Known limitations and roadmap

- **Time signatures.** JP misses many 2/2, 3/2, 9/8 and 6/4 signatures. It has no class for 2/4, 5/4, 7/8, or the C and ¢ symbols (C still clicks correctly because 4/4 is the default). Next step: retrain it on rendered scores with balanced meters, which `tools/benchmark/generate.py` can produce with exact labels.
- **Single-staff phone photos.** Only 58% of these pages get every measure. DxpDet was trained on 140 handwritten pages, so more printed single-staff training data should help.
- **Repeats are not read.** Repeat signs, first/second endings and D.C./D.S. are not detected, so the click track plays the page once as written. Pickup measures count as full measures.
- **Tempo.** Only the first tempo marking on a page is used. Changes like rit. or a new tempo in the middle of a page are not followed, and the note value in a metronome mark (♩ or ♩.) is not read.
- **Timing.** Clicks are scheduled against absolute times so they don't drift. They are not sample-accurate audio scheduling.
- **Deployment.** The app talks plain HTTP to a server on your own network. A public deployment needs HTTPS.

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

**Android app:** open `android/` in Android Studio and run it on an emulator. It talks to the local backend at `http://10.0.2.2:18080/api/`. For a phone on the same Wi-Fi network, run `./gradlew installDebug -PapiBaseUrl=http://<your computer's IP>:18080/api/`.

## Tests

```bash
.venv/bin/pip install pytest && (cd recognition && ../.venv/bin/python -m pytest tests)   # recognition, 15 tests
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
deployment/local/   One-command local setup (Docker Compose for MariaDB, Redis, Nginx)
tools/benchmark/    Synthetic score generator and end-to-end evaluation
docs/               Images for this README and evaluation details
```

## Tech stack

**Android:** Kotlin, Retrofit, OkHttp, SoundPool · **Backend:** Java 17, Spring Boot 3.5, Spring Security (JWT), JPA/Hibernate, MariaDB, Redis (Redisson), PDFBox · **Admin console:** React, Vite · **Recognition:** Python, Flask, ONNX Runtime, OpenCV, Ultralytics YOLOv8, PaddleOCR (PP-OCRv4)

## Credits

Mezzo is designed and owned by Derick Shu, including the detection models and the BPM and click-track logic.

Training data: [AudioLabs v2](https://github.com/apacha/OMR-Datasets) measure annotations and [MUSCIMA++](https://ufal.mff.cuni.cz/muscima) (CC BY-NC-SA 4.0). Built with [Ultralytics YOLOv8](https://github.com/ultralytics/ultralytics), [PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR) and, for the benchmark, [Verovio](https://www.verovio.org).

## License

[AGPL-3.0](LICENSE), the same license as Ultralytics YOLOv8, which the detectors were trained with. The training datasets have their own terms; MUSCIMA++ is for non-commercial use.
