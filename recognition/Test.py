"""Send one page image to a running recognition server and print the result.

Usage: python Test.py path/to/page.jpg [single|dual]
"""
import base64
import json
import sys
import urllib.request

import cv2

URL = "http://127.0.0.1:6000/RunImage"


def run_image(path, model="dual"):
    image = cv2.imread(path)
    if image is None:
        raise SystemExit(f"Cannot read image: {path}")
    _, encoded = cv2.imencode('.jpg', image)
    body = json.dumps({"page": 1, "Model": model, "Image": base64.b64encode(encoded.tobytes()).decode()}).encode()
    request = urllib.request.Request(URL, data=body, headers={'Content-Type': 'application/json'})
    with urllib.request.urlopen(request, timeout=60) as response:
        result = json.loads(response.read())
    if 'msg' in result:
        raise SystemExit(result['msg'])
    res = result['Res']
    measures = sum(len(line) for line in res['beat'].values()) + sum(n - 1 for line in res['rests'].values() for n in line.values())
    print(f"tempo: {res['velocity'] or '-'}  bpm: {res['bpm'] or '-'}  lines: {len(res['beat'])}  measures: {measures}")
    for line, cells in res['beat'].items():
        print(f"  line {line}: " + " ".join(sig or "." for sig in cells.values()))
    return result


if __name__ == '__main__':
    run_image(sys.argv[1] if len(sys.argv) > 1 else "sample.jpg", sys.argv[2] if len(sys.argv) > 2 else "dual")
