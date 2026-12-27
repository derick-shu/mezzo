"""Tell real measures from titles and framed text: a measure has five staff lines running through it."""
import cv2
import numpy as np

STAFF_SHARE = 1 / 2.44   # staff height as a share of the box height (0.72 staff heights of room on each side)


def staff_score(img, box):
    """The share of the box's width that is crossed by at least four thin, long horizontal lines."""
    h, w = img.shape[:2]
    x1, y1, x2, y2 = max(0, int(box[0])), max(0, int(box[1])), min(w, int(box[2])), min(h, int(box[3]))
    if x2 - x1 < 12 or y2 - y1 < 20:
        return 0.0
    crop = img[y1:y2, x1:x2]
    gap = (y2 - y1) * STAFF_SHARE / 4
    # Black-hat keeps dark things thinner than a staff space (lines) and ignores shadows and thick beams.
    thin = cv2.morphologyEx(crop, cv2.MORPH_BLACKHAT, np.ones((max(3, round(0.7 * gap)), 1), np.uint8))
    # Only long horizontal strokes survive this, so letters, note heads and stems disappear.
    lines = cv2.morphologyEx(thin, cv2.MORPH_OPEN, np.ones((1, max(7, round(2.2 * gap))), np.uint8))
    strong = lines > max(4.0, 0.3 * np.percentile(lines, 97))
    starts = strong[1:] & ~strong[:-1]
    return float(np.mean(starts.sum(axis=0) >= 4))


def has_neighbor(box, boxes):
    """Real measures sit side by side: another box at the same height starts where this one ends, or the reverse."""
    x1, y1, x2, y2 = box[:4]
    h = y2 - y1
    return any(o is not box and abs(o[1] - y1) < 0.2 * h and abs(o[3] - y2) < 0.2 * h
               and min(abs(o[0] - x2), abs(x1 - o[2])) < 0.25 * h for o in boxes)


def drop_text(img, boxes):
    """Remove detected "measures" that are really text, like a big title or a framed instrument name.

    boxes: [[x1, y1, x2, y2, class, confidence], ...]. Losing a real measure is worse than keeping a false one, so
    a box is only removed if it has no staff lines, touches no other measure, and the detector was not very sure
    about it. If most of the page would go, the picture is too poor to judge and nothing is removed.
    """
    kept = [b for b in boxes if b[5] >= 0.93 or has_neighbor(b, boxes) or staff_score(img, b) >= 0.08]
    return kept if 2 * len(kept) > len(boxes) else boxes
