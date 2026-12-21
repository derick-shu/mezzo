# Mezzo web demo

Upload a score (photos, scans or a PDF) and see the measures and time signatures Mezzo finds, the click track it builds, and hear it in the browser. It runs the code in [`recognition/`](https://github.com/derick-shu/mezzo/tree/main/recognition) unchanged and follows the same tempo and meter rules as the app. No Docker, Java or database needed.

## Run it on your computer

From the root of the [mezzo repository](https://github.com/derick-shu/mezzo), with Python 3.10 to 3.13:

```bash
python3 -m venv .venv
.venv/bin/pip install -r recognition/requirements.txt -r demo/requirements.txt
.venv/bin/python demo/app.py
```

Then open http://127.0.0.1:7860. The models download on the first run (about 100 MB).

## Put it on Hugging Face Spaces

`make_space.sh` collects everything a Space needs into one folder:

```bash
bash demo/make_space.sh ../mezzo-space
```

Upload that folder to a Gradio Space. The models are not in it; the Space downloads them from this project's GitHub release when it starts.
