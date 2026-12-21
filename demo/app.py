"""Mezzo web demo: upload a score, see what the recognizer finds, and hear the click track.

Uses the recognition code in recognition/ as it is; no backend, database or Android app needed.

Run from the repo root:
    .venv/bin/pip install -r recognition/requirements.txt -r demo/requirements.txt
    .venv/bin/python demo/app.py
"""
import hashlib
import os
import sys
import tempfile
import urllib.request
import zipfile

import cv2
import gradio as gr
import numpy as np
import pypdfium2
from PIL import Image

import click_track

HERE = os.path.dirname(os.path.abspath(__file__))
# Next to this file when deployed (see make_space.sh), one folder up in the repo.
RECOGNITION = next(p for p in (os.path.join(HERE, 'recognition'), os.path.join(HERE, '..', 'recognition')) if os.path.isdir(p))
MODELS_URL = 'https://github.com/derick-shu/mezzo/releases/download/models-v1/mezzo-models-v1.zip'
MODELS_SHA256 = 'd43ad4f5b61db248ddfa25966becc79c793687ac03bf2da24b0019fbab27a0cf'
MODELS = ['model/SegDet.onnx', 'model/DxpDet.onnx', 'model/JP.onnx'] + \
         [f'onnxocr/models/ppocrv4/{m}/{m}.onnx' for m in ('det', 'rec', 'cls')]

MAX_PAGES = 10
MAX_PIXELS = 50_000_000    # one uploaded photo; the largest phone photos are about 48 MP
PDF_DPI = 150              # the same as the backend
MAX_AUDIO_SECONDS = 600
GRAND, SINGLE = 'Piano or other grand staff', 'Single staff (one line of music)'


def download_models():
    if all(os.path.isfile(os.path.join(RECOGNITION, m)) for m in MODELS):
        return
    print('Downloading the models...')
    with tempfile.TemporaryDirectory() as tmp:
        path = os.path.join(tmp, 'models.zip')
        urllib.request.urlretrieve(MODELS_URL, path)
        with open(path, 'rb') as f:
            if hashlib.sha256(f.read()).hexdigest() != MODELS_SHA256:
                raise RuntimeError('The downloaded models do not match the expected checksum')
        with zipfile.ZipFile(path) as z:
            z.extractall(os.path.dirname(os.path.abspath(RECOGNITION)))  # the zip holds recognition/...


def load_recognizer():
    download_models()
    os.chdir(RECOGNITION)  # models load from relative paths
    sys.path.insert(0, os.getcwd())
    import MainServer
    return MainServer.ImgProcess()


def read_pdf(path, room):
    try:
        pdf = pypdfium2.PdfDocument(path)
    except pypdfium2.PdfiumError:
        raise gr.Error('This PDF could not be opened. It may be damaged or password protected.')
    try:
        if len(pdf) > room:
            raise gr.Error(f'The demo reads up to {MAX_PAGES} pages at a time.')
        pages = []
        for page in pdf:
            # Recognition resizes to 2048 px wide anyway, so very large pages are rendered smaller.
            scale = min(PDF_DPI / 72, 3000 / max(page.get_size()))
            pages.append(page.render(scale=scale).to_numpy().copy())  # BGR, like OpenCV
        return pages
    finally:
        pdf.close()


def read_image(path):
    try:
        with Image.open(path) as image:  # reads the size only, before anything is unpacked
            width, height = image.size
    except (OSError, Image.DecompressionBombError):
        raise gr.Error('This file is not an image the demo can read. Use PNG, JPG or PDF.')
    if width * height > MAX_PIXELS:
        raise gr.Error('This image is too large. Use one under 50 megapixels.')
    image = cv2.imread(path)
    if image is None:
        raise gr.Error('This file is not an image the demo can read. Use PNG, JPG or PDF.')
    return image


def load_pages(paths):
    pages = []
    for path in paths:
        if path.lower().endswith('.pdf'):
            pages += read_pdf(path, MAX_PAGES - len(pages))
        else:
            pages.append(read_image(path))
        if len(pages) > MAX_PAGES:
            raise gr.Error(f'The demo reads up to {MAX_PAGES} pages at a time.')
    return pages


def recognize(paths, score_type, bpm, progress=gr.Progress()):
    if not paths:
        raise gr.Error('Add a score first: a photo, a scan or a PDF.')
    parse_bpm(bpm)  # complain before the slow part, not after
    pages = load_pages(paths)
    results, pictures = [], []
    for number, page in enumerate(pages, 1):
        progress((number - 1, len(pages)), desc=f'Reading page {number} of {len(pages)}')
        result, picture = RECOGNIZER.RunTool(page, single_staff=score_type == SINGLE)
        if not result['beat']:
            other = GRAND if score_type == SINGLE else SINGLE
            raise gr.Error(f'No measures found on page {number}. Is it a page of sheet music? If so, try "{other}".')
        results.append(result)
        pictures.append((cv2.cvtColor(picture, cv2.COLOR_BGR2RGB), f'Page {number}'))
    return pictures, results, *play(results, bpm)


def clock(seconds):
    return f'{int(seconds) // 60}:{int(seconds) % 60:02d}'


def parse_bpm(text):
    text = (text or '').strip()
    if not text:
        return None
    if not (text.isascii() and text.isdigit() and 10 <= int(text) <= 300):
        raise gr.Error('The practice tempo must be a number from 10 to 300, or empty.')
    return int(text)


def play(results, bpm):
    """The summary, the click track table and the audio. Runs again, without recognition, when the BPM changes."""
    if not results:
        return '', None, None
    bpm = parse_bpm(bpm)
    track = click_track.build(results, bpm)
    rows, start = [], 0.0
    for part in track:
        first, last = part['first'], part['last']
        rows.append([part['page'], f'{first} to {last}' if last > first else str(first), f"{part['beat']}/{part['note']}",
                     f"{part['bpm']:g}", clock(start)])
        start += (last - first + 1) * part['beat'] * click_track.click_seconds(part, track)

    word = next((r['velocity'] for r in results if r['velocity']), '')
    mark = next((r['bpm'] for r in results if r['bpm']), None)
    read = ' '.join(filter(None, [word.capitalize(), f'at {mark} BPM' if mark else '']))
    if read:
        tempo = f'Tempo read from the score: **{read}**.'
    else:
        tempo = 'No tempo marking was read.'
    if bpm or not read:
        tempo += f' Playing at {bpm or click_track.DEFAULT_BPM} BPM.'
    summary = f"**{track[-1]['last']} measures** found, {clock(start)} long. {tempo}"
    if start > MAX_AUDIO_SECONDS:
        summary += f' The audio stops after {MAX_AUDIO_SECONDS // 60} minutes.'
    return summary, rows, (click_track.SAMPLE_RATE, click_track.render(track, MAX_AUDIO_SECONDS))


def sample(name):
    return os.path.join(RECOGNITION, 'samples', name)


def build_page():
    # Uploaded files and results are deleted from the server after an hour.
    with gr.Blocks(title='Mezzo', analytics_enabled=False, delete_cache=(600, 3600)) as page:
        gr.Markdown('# Mezzo\nA metronome that reads sheet music. Add a score, and Mezzo finds every measure, reads the time '
                    'signatures and the tempo, and plays a click track that follows the piece. '
                    '[Code and Android app on GitHub](https://github.com/derick-shu/mezzo)')
        results = gr.State()
        with gr.Row():
            with gr.Column(scale=2, min_width=300):
                files = gr.File(label=f'Score: photos, scans or a PDF, up to {MAX_PAGES} pages', file_count='multiple',
                                file_types=['.png', '.jpg', '.jpeg', '.webp', '.pdf'], allow_reordering=True, height=170)
                score_type = gr.Radio([GRAND, SINGLE], value=GRAND, label='Type of score')
                button = gr.Button('Read the score', variant='primary')
                bpm = gr.Textbox(label='Practice tempo (BPM)', placeholder='Same as the score', max_lines=1)
                gr.Examples([[[os.path.join(HERE, 'samples', 'changing-meters.png')], GRAND],
                             [[sample('grand-staff-piano-photo.jpg')], GRAND], [[sample('single-staff-flute.png')], SINGLE]], [files, score_type], label='Or try one of these',
                            example_labels=['Piano, changing meters', 'Piano, phone photo', 'Flute'])
            with gr.Column(scale=3, min_width=300):
                summary = gr.Markdown()
                audio = gr.Audio(label='Click track (the first beat of each measure is higher)', interactive=False, buttons=['download'])
                gr.Markdown('**What Mezzo sees:** measures in green, time signatures in light blue')
                pages = gr.Gallery(label='Pages with the measures boxed', show_label=False, columns=1, height=620,
                                   object_fit='contain', preview=True, interactive=False)
                table = gr.Dataframe(headers=['Page', 'Measures', 'Time signature', 'BPM', 'Starts at'], interactive=False,
                                     label='Click track, measure by measure')
        gr.Markdown('Mezzo does not read repeats or tempo changes in the middle of a page yet: it plays each page once, as written. '
                    'Uploads are deleted after about an hour.')
        heard = [summary, table, audio]
        # One at a time: the models are shared, and so is the PDF reader.
        button.click(recognize, [files, score_type, bpm], [pages, results, *heard], concurrency_limit=1)
        gr.on([bpm.submit, bpm.blur], play, [results, bpm], heard, show_progress='hidden')
    return page


RECOGNIZER = load_recognizer()
demo = build_page()

if __name__ == '__main__':
    demo.launch(theme=gr.themes.Default(primary_hue='emerald'), max_file_size='25mb',
                footer_links=['gradio'], run_history=False)
