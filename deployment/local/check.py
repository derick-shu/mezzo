"""Read-only checks by default; --image creates an isolated verification user/work."""
from pathlib import Path
import argparse
import base64
import hashlib
import http.cookiejar
import json
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

HERE = Path(__file__).resolve().parent
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--image", type=Path, help="Use your own score image to verify real upload/recognition")
args = parser.parse_args()
settings = dict(line.split("=", 1) for line in (HERE / ".env").read_text().splitlines() if "=" in line and not line.startswith("#"))
base = "http://127.0.0.1:18081"
jar = http.cookiejar.CookieJar()
client = urllib.request.build_opener(urllib.request.ProxyHandler({}), urllib.request.HTTPCookieProcessor(jar))
checks = {}
def request(path, body=None, headers=None, method=None):
    req = urllib.request.Request(base + path, data=body, headers=headers or {}, method=method)
    with client.open(req, timeout=180) as r:
        return r.status, r.read()
def api(path, payload=None, method=None, csrf=None):
    headers = {"Content-Type": "application/json"}
    if csrf:
        headers["X-Admin-CSRF"] = csrf
    status, raw = request(path, json.dumps(payload).encode() if payload is not None else None, headers, method)
    data = json.loads(raw)
    if data.get("code", 200) != 200:
        raise RuntimeError(f"API error at {path}: code {data.get('code')}")
    return data
checks["health"] = api("/api/actuator/health")["status"]
status, html = request("/")
checks["web"] = status == 200 and b"AI Sheet Music" in html
try:
    request("/api/admin/users")
    raise RuntimeError("Unauthenticated admin request was accepted")
except urllib.error.HTTPError as e:
    if e.code != 401:
        raise
    checks["admin_requires_login"] = True
session = api("/api/admin/session", {"username": "admin", "password": settings["LOCAL_ADMIN_PASSWORD"]})
csrf = session["data"]["csrfToken"]
checks["admin_login"] = True
checks["users_page"] = api("/api/admin/users?page=1&size=20").get("code", 200) == 200
checks["works_page"] = api("/api/admin/works?page=1&size=20").get("code", 200) == 200
apk = HERE / ".runtime/data/download/ai-sheet-music.apk"
if apk.exists():
    _, raw = request("/api/download/ai-sheet-music.apk")
    checks["apk_download_matches_local_build"] = hashlib.sha256(raw).digest() == hashlib.sha256(apk.read_bytes()).digest()
    if not checks["apk_download_matches_local_build"]:
        raise RuntimeError("Download is not the local APK")
if args.image:
    image = args.image.resolve()
    if not image.is_file():
        raise SystemExit("The score image does not exist")
    code = "local-check-" + uuid.uuid4().hex
    api("/api/login/device/code", {"deviceName": "Local verification", "code": code})
    users = api("/api/admin/users?page=1&size=100&q=" + urllib.parse.quote(code))
    if not users.get("rows"):
        # User search covers nicknames in the current implementation.
        users = api("/api/admin/users?page=1&size=100&q=Local%20verification")
    user = next((u for u in users["rows"] if u.get("deviceCode") == code), None)
    if user is None:
        user = max(users["rows"], key=lambda u: u["id"])
    def upload(file, part):
        boundary = "LocalBoundary" + uuid.uuid4().hex
        buf = bytearray()
        def field(name, value):
            buf.extend(f'--{boundary}\r\nContent-Disposition: form-data; name="{name}"\r\n\r\n{value}\r\n'.encode())
        for k, v in {"userId": user["id"], "name": "Local verification " + part, "type": 1, "accessType": 1}.items():
            field(k, v)
        filename = "score.pdf" if part == "pdf" else "score" + file.suffix.lower()
        mime = "application/pdf" if part == "pdf" else "image/jpeg" if file.suffix.lower() in [".jpg", ".jpeg"] else "image/png"
        buf.extend(f'--{boundary}\r\nContent-Disposition: form-data; name="{part}"; filename="{filename}"\r\nContent-Type: {mime}\r\n\r\n'.encode())
        buf.extend(file.read_bytes())
        buf.extend(f'\r\n--{boundary}--\r\n'.encode())
        _, raw = request("/api/admin/works", bytes(buf), {"Content-Type": "multipart/form-data; boundary=" + boundary, "X-Admin-CSRF": csrf})
        result = json.loads(raw)
        if result.get("code") != 200:
            raise RuntimeError("Upload rejected")
        work_id = result["data"]
        deadline = time.monotonic() + 180
        while time.monotonic() < deadline:
            detail = api(f"/api/admin/works/{work_id}")["data"]
            state = detail["work"]["status"]
            state = state.get("code") if isinstance(state, dict) else state
            if state == 2:
                raise RuntimeError(f"Recognition failed for {part}; inspect backend/model logs")
            if state == 1:
                if not detail.get("beats"):
                    raise RuntimeError("Recognition completed without beat data")
                api(f"/api/admin/works/{work_id}", method="DELETE", csrf=csrf)
                deleted = api(f"/api/admin/works/{work_id}")["data"]["work"]["deleted"]
                api(f"/api/admin/works/{work_id}/restore", {}, method="POST", csrf=csrf)
                restored = not api(f"/api/admin/works/{work_id}")["data"]["work"]["deleted"]
                return {"work_id": work_id, "status": "Complete", "beat_pages": len(detail["beats"]), "soft_delete_restore": bool(deleted and restored)}
            time.sleep(1)
        raise TimeoutError("Recognition did not complete within 180 seconds")
    checks["image_upload_recognition"] = upload(image, "images")
    from PIL import Image
    pdf = HERE / ".runtime/check-score.pdf"
    with Image.open(image) as img:
        img.convert("RGB").save(pdf, "PDF", resolution=150)
    checks["pdf_upload_recognition"] = upload(pdf, "pdf")
print(json.dumps(checks, ensure_ascii=False, indent=2))
(HERE / ".runtime/check-results.json").write_text(json.dumps(checks, indent=2), encoding="utf-8")
if checks["health"] != "UP" or not checks["web"]:
    raise SystemExit("Health/Web check failed")
