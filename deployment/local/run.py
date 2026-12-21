"""Start one service in the foreground; Ctrl+C stops it."""
from pathlib import Path
import argparse
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[2]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("service", choices=["backend", "recognition"])
args = parser.parse_args()
if args.service == "recognition":
    cmd = [sys.executable, "MainServer.py"]
    cwd = ROOT / "recognition"
else:
    backend = ROOT / "backend"
    cfg = ROOT / "deployment/local/.runtime/application-local.yaml"
    if not cfg.exists() or not (backend / "target/ai-music-beat.jar").exists():
        raise SystemExit("Run prepare.py and build the backend first")
    cmd = ["java", "-Dloader.path=" + (backend / "target/lib").as_posix(), "-jar", str(backend / "target/ai-music-beat.jar"), "--spring.config.additional-location=" + cfg.as_uri()]
    cwd = backend
try:
    raise SystemExit(subprocess.call(cmd, cwd=cwd))
except KeyboardInterrupt:
    pass
