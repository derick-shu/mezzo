"""Non-destructive environment inventory for humans and Claude Code."""
from pathlib import Path
import json
import os
import platform
import shutil
import socket
import subprocess

def run(argv):
    try:
        result = subprocess.run(argv, text=True, capture_output=True, timeout=15)
        return {"exit_code": result.returncode, "output": (result.stdout + result.stderr).strip()[:2500]}
    except (OSError, subprocess.TimeoutExpired) as e:
        return {"error": str(e)}
home = Path.home()
candidates = [os.environ.get("ANDROID_HOME"), os.environ.get("ANDROID_SDK_ROOT")]
candidates += [str(home / "Library/Android/sdk"), str(home / "AppData/Local/Android/Sdk"), str(home / "Android/Sdk")]
sdk = next((Path(p) for p in candidates if p and (Path(p) / "platform-tools").exists()), None)
adb = shutil.which("adb") or (str(sdk / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb")) if sdk else None)
info = {"os": platform.platform(), "architecture": platform.machine(), "python": platform.python_version(), "sdk": str(sdk) if sdk else None}
for name, args in {"java": ["-version"], "node": ["--version"], "npm": ["--version"], "docker": ["version", "--format", "{{.Server.Version}}"]}.items():
    path = shutil.which(name)
    if path and os.name == "nt" and path.endswith((".cmd", ".bat")):
        info[name] = run(["cmd", "/c", path] + args)
    else:
        info[name] = run([path] + args) if path else {"error": "Not found in PATH"}
info["adb"] = run([adb, "devices", "-l"]) if adb else {"error": "Not found"}
if sdk:
    info["sdk_platforms"] = [p.name for p in (sdk / "platforms").glob("*")]
    info["build_tools"] = [p.name for p in (sdk / "build-tools").glob("*")]
try:
    info["lan_candidates"] = sorted({x[4][0] for x in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET) if not x[4][0].startswith("127.")})
except socket.gaierror as e:
    info["lan_candidates"] = []
    info["hostname_resolution_error"] = str(e)
if platform.system() == "Darwin":
    info["network_interfaces"] = run(["/sbin/ifconfig"])
elif os.name == "nt":
    info["network_interfaces"] = run(["ipconfig"])
else:
    info["network_interfaces"] = run(["ip", "-4", "addr"])
info["ports"] = {}
for port in [6000, 13306, 16402, 18080, 18081]:
    with socket.socket() as s:
        s.settimeout(1)
        info["ports"][str(port)] = "in_use_or_running" if s.connect_ex(("127.0.0.1", port)) == 0 else "not_listening"
print(json.dumps(info, ensure_ascii=False, indent=2))
