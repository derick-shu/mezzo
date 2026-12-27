"""Turn recognized pages into a click track, with the same rules as the Mezzo backend and app.

The rules come from the backend's ImageRecognitionConsumer (meters, tempo, merging) and the app's
BeatDetailActivity (how long one click lasts).
"""
import numpy as np

# Lower end of each tempo word's BPM range, as in the backend's MusicTempo.
TEMPO_BPM = {'prestissimo': 178, 'vivacissimo': 141, 'allegrissimo': 151, 'presto': 168, 'vivace': 133, 'allegro': 110,
             'allegretto': 98, 'moderato': 86, 'andantino': 78, 'andante': 73, 'adagietto': 66, 'adagio': 56, 'grave': 20,
             'larghetto': 51, 'lento': 41, 'largo': 46, 'larghissimo': 10, 'marcia': 84}
DEFAULT_BPM = 60
SAMPLE_RATE = 22050


def build(pages, bpm=None):
    """pages: the "Res" of each page, in order. bpm: play the whole piece at this tempo instead of the printed one.

    Returns one dict per run of identical measures: page, first, last (measure numbers), beat, note, bpm.
    """
    beat, note, printed = 4, 4, None  # 4/4 until a time signature is read; both carry over to later pages
    track, number = [], 0
    for page, res in enumerate(pages, 1):
        printed = res['bpm'] or TEMPO_BPM.get(res['velocity']) or printed
        page_bpm = bpm or printed or DEFAULT_BPM
        for line in sorted(res['beat']):
            for column in sorted(res['beat'][line]):
                meter = res['beat'][line][column]
                if meter:
                    beat, note = map(int, meter.split('-'))
                first = number + 1
                number += res.get('rests', {}).get(line, {}).get(column, 1)  # a multi-measure rest is several measures
                last = track[-1] if track else None
                if last and (last['page'], last['beat'], last['note'], last['bpm']) == (page, beat, note, page_bpm):
                    last['last'] = number
                else:
                    track.append(dict(page=page, first=first, last=number, beat=beat, note=note, bpm=page_bpm))
    return track


def click_seconds(part, track):
    """The BPM counts the beat of the first time signature: after 3/4 at 120, the eighths of a 6/8 run at 240."""
    return 60 / (part['bpm'] * part['note'] / track[0]['note'])


def schedule(track):
    """Every click as (time in seconds, is it the first beat of a measure), plus the total length."""
    clicks, start = [], 0.0
    for part in track:
        step = click_seconds(part, track)
        count = (part['last'] - part['first'] + 1) * part['beat']
        # Times are multiplied out from the start of the part, so rounding never adds up.
        clicks += [(start + i * step, i % part['beat'] == 0) for i in range(count)]
        start += count * step
    return clicks, start


def _click(frequency, volume):
    t = np.arange(int(0.04 * SAMPLE_RATE)) / SAMPLE_RATE
    return volume * np.sin(2 * np.pi * frequency * t) * np.exp(-t * 120)


def render(track, max_seconds):
    """The click track as 16-bit audio, cut off at max_seconds."""
    clicks, length = schedule(track)
    audio = np.zeros(int(min(length, max_seconds) * SAMPLE_RATE) + 1, dtype=np.float32)
    strong, weak = _click(1760, 0.9), _click(1175, 0.5)
    for time, first_beat in clicks:
        at = round(time * SAMPLE_RATE)
        if at >= len(audio):
            break
        sound = (strong if first_beat else weak)[:len(audio) - at]
        audio[at:at + len(sound)] += sound
    return (np.clip(audio, -1, 1) * 32767).astype(np.int16)
