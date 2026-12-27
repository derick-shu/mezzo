"""Read multi-measure rests: one printed measure with a thick bar and a number ("8" = wait 8 measures).

Works on single-staff measure boxes from DxpDet, which leave the same room above and below the staff.
"""
import os

import cv2
import numpy as np

STAFF_SHARE = 1 / 2.44   # staff height as a share of the box height (0.72 staff heights of room on each side)
MAX_BARS = 99
OTHER = 10               # the digit reader's class for "not a digit"

_weights = None


def normalize(box, paper):
    """A cut-out character as the digit reader's input: ink = 1, paper = 0, 20 px tall in a 24 x 24 square."""
    h, w = box.shape
    scale = min(20 / h, 22 / w)
    small = cv2.resize(box, (max(1, round(w * scale)), max(1, round(h * scale))), interpolation=cv2.INTER_AREA if scale < 1 else cv2.INTER_LINEAR)
    ink = np.clip((paper - small.astype(np.float32)) / max(20.0, paper - float(small.min())), 0, 1)
    square = np.zeros((24, 24), np.float32)
    y, x = (24 - ink.shape[0]) // 2, (24 - ink.shape[1]) // 2
    square[y:y + ink.shape[0], x:x + ink.shape[1]] = ink
    return square.ravel()


def read_digit(box, paper):
    """(digit or OTHER, how sure from 0 to 1). The network comes from tools/training/train_rest_digits.py."""
    global _weights
    if _weights is None:
        with np.load(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'rest_digits.npz')) as f:
            _weights = {k: f[k].astype(np.float32) for k in f}
    n = _weights
    with np.errstate(all='ignore'):  # NumPy on Apple chips can warn about matrix products that are fine
        out = n['w2'] @ np.maximum(n['w1'] @ normalize(box, paper) + n['b1'], 0) + n['b2']
    out = np.exp(out - out.max())
    best = int(out.argmax())
    return best, float(out[best] / out.sum())


def find_bar(img, box):
    """The thick horizontal bar on the middle of the staff, as (left, right) in page pixels, or None."""
    x1, y1, x2, y2 = box
    crop = img[y1:y2, x1:x2]
    h, w = crop.shape
    staff = h * STAFF_SHARE
    ink = (crop < np.percentile(crop, 90) * 0.62).astype(np.uint8)
    # Keeps only shapes that are both thick and long: staff lines are too thin, notes and stems too short.
    kernel = np.ones((max(3, round(0.13 * staff)), max(8, round(0.6 * staff))), np.uint8)
    count, _, stats, centers = cv2.connectedComponentsWithStats(cv2.morphologyEx(ink, cv2.MORPH_OPEN, kernel))
    bars = [stats[i] for i in range(1, count)
            if abs(centers[i][1] - h / 2) < 0.22 * staff  # beams sit higher or lower than the middle line
            and stats[i][cv2.CC_STAT_HEIGHT] < 0.5 * staff]
    if sum(b[cv2.CC_STAT_WIDTH] for b in bars) < 0.3 * w:
        return None
    # A slightly tilted bar can come out in pieces, so measure from the first to the last.
    left, right = int(min(b[0] for b in bars)), int(max(b[0] + b[2] for b in bars))
    if sum(b[cv2.CC_STAT_WIDTH] for b in bars) < 0.85 * (right - left):
        return None  # short pieces with gaps between them are beams
    return x1 + left, x1 + right


def top_line(img, box, bar):
    """Where the top staff line starts, looking only above the bar. A digit that touches it must be cut free."""
    _, y1, _, y2 = box
    staff = (y2 - y1) * STAFF_SHARE
    guess = (y1 + y2 - staff) / 2
    first = max(0, int(guess - 0.2 * staff))
    crop = img[first:int(guess + 0.2 * staff), bar[0]:bar[1]]
    rows = (crop < np.percentile(crop, 90) * 0.75).mean(axis=1) if crop.size else np.array([])
    lines = np.where(rows > 0.6)[0]
    return first + int(lines[0]) if len(lines) else int(guess)


def find_number(img, box, bar):
    """The number centered above the bar, or None."""
    _, y1, _, y2 = box
    staff = (y2 - y1) * STAFF_SHARE
    middle = (bar[0] + bar[1]) / 2
    staff_top = top_line(img, box, bar)
    left = max(0, int(middle - 1.6 * staff))
    options = []
    # The lower strip cuts off words printed higher up, whose letters can touch the number. The darker cutoffs
    # separate digits that blur together, as in a small "10".
    for reach, cutoff in ((1.35, 0.68), (0.8, 0.68), (1.35, 0.52), (0.8, 0.52), (0.8, 0.4)):
        crop = img[max(0, int(staff_top - reach * staff)):staff_top, left:int(middle + 1.6 * staff)]
        if crop.size == 0:
            continue
        paper = float(np.percentile(crop, 90))
        count, _, stats, _ = cv2.connectedComponentsWithStats((crop < paper * cutoff).astype(np.uint8))
        blobs = sorted((x, y, x + w, y + h) for x, y, w, h, _ in stats[1:] if 0.28 * staff < h < 0.85 * staff and 0.08 * staff < w < 0.8 * staff)
        read = {b: read_digit(crop[b[1]:b[3], b[0]:b[2]], paper) for b in blobs}

        def beside(a, b):
            return (-0.1 * staff < b[0] - a[2] < 0.18 * staff and abs((a[1] + a[3]) - (b[1] + b[3])) < 0.24 * staff
                    and abs((a[3] - a[1]) - (b[3] - b[1])) < 0.15 * staff)

        pairs = [(a, b) for a in blobs for b in blobs if a != b and beside(a, b)]
        for group in [(b,) for b in blobs] + pairs:
            digits = [read[b] for b in group]
            offset = abs((group[0][0] + group[-1][2]) / 2 + left - middle) / staff
            if offset > 0.5 or any(d == OTHER for d, _ in digits):
                continue
            if len(group) == 2 and any(o not in group and (beside(o, group[0]) or beside(group[1], o)) for o in blobs):
                continue  # three or more in a row is a word next to the number, as in "accel. 2"
            value = int(''.join(str(d) for d, _ in digits))
            # A single digit that is half of a number loses to the whole number.
            half = len(group) == 1 and any(group[0] in p and all(read[b][0] != OTHER for b in p) for p in pairs)
            if 2 <= value <= MAX_BARS:
                sure = min(sure for _, sure in digits)
                options.append((sure - 0.6 * offset - 0.3 * half, value, sure))
    if not options:
        return None
    _, value, sure = max(options)
    return value if sure > 0.5 else None


def read_bars(img, box, sharp=None):
    """How many measures this box stands for: the number above a thick bar, or 1 for an ordinary measure.

    sharp is a function that returns the same page at twice the size; small digits are read from it.
    """
    h, w = img.shape[:2]
    x1, y1, x2, y2 = max(0, int(box[0])), max(0, int(box[1])), min(w, int(box[2])), min(h, int(box[3]))
    if x2 - x1 < 10 or y2 - y1 < 20:
        return 1
    bar = find_bar(img, (x1, y1, x2, y2))
    if not bar:
        return 1
    if sharp:
        return find_number(sharp(), (2 * x1, 2 * y1, 2 * x2, 2 * y2), (2 * bar[0], 2 * bar[1])) or 1
    return find_number(img, (x1, y1, x2, y2), bar) or 1
