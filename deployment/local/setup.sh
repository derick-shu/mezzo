#!/usr/bin/env bash
# Build Mezzo and start the whole stack on this computer (macOS or Linux).
#
#   bash deployment/local/setup.sh          build everything, start it, run an end-to-end check
#   bash deployment/local/setup.sh --web    same, and also rebuild the admin console (needs Node.js 20+)
#   bash deployment/local/stop.sh           stop it again (database and uploads are kept)
#
# Needs: Docker Desktop (running), Java 17+, Python 3.10-3.13, internet for the first build.
# Logs go to deployment/local/.runtime/logs/ (setup.log, backend.log, recognition.log).
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
HERE="$ROOT/deployment/local"
LOGS="$HERE/.runtime/logs"
MODELS_URL="https://github.com/derick-shu/mezzo/releases/download/models-v1/mezzo-models-v1.zip"
mkdir -p "$LOGS"
exec > >(tee "$LOGS/setup.log") 2>&1

REBUILD_WEB=0
[ "${1:-}" = "--web" ] && REBUILD_WEB=1

step() { printf '\n==> %s\n' "$*"; }
fail() { printf '\nSTOPPED: %s\nFull log: %s\n' "$*" "$LOGS/setup.log"; exit 1; }
wait_for_up() {  # url, seconds
  local i=0
  while [ "$i" -lt "$2" ]; do
    curl -fsS --max-time 5 "$1" 2>/dev/null | grep -q '"UP"' && return 0
    sleep 1; i=$((i + 1))
  done
  return 1
}
stop_pid() {
  if [ -f "$1" ]; then kill "$(cat "$1")" 2>/dev/null; rm -f "$1"; sleep 1; fi
}

step "Checking tools"
JAVA=""
if [ -x /usr/libexec/java_home ] && JH="$(/usr/libexec/java_home -v 17+ 2>/dev/null)"; then
  export JAVA_HOME="$JH"
fi
for c in "${JAVA_HOME:+$JAVA_HOME/bin/java}" java /opt/homebrew/opt/openjdk@17/bin/java /opt/homebrew/opt/openjdk/bin/java /usr/local/opt/openjdk@17/bin/java; do
  [ -n "$c" ] || continue
  major="$("$c" -version 2>&1 | awk -F'"' '/version/ {split($2, v, "."); print (v[1] == "1" ? v[2] : v[1]); exit}')"
  if [ -n "$major" ] && [ "$major" -ge 17 ] 2>/dev/null; then JAVA="$c"; break; fi
done
[ -n "$JAVA" ] || fail "Java 17 or newer is needed. Install it with:  brew install --cask temurin@17"
if [ "$JAVA" != "${JAVA_HOME:-}/bin/java" ]; then  # make the Maven wrapper use the same Java
  if [ "$JAVA" = "java" ]; then unset JAVA_HOME; else export JAVA_HOME="$(cd "$(dirname "$JAVA")/.." && pwd)"; fi
fi
echo "Java $major ($JAVA)"

PY=""
for c in python3.12 python3.11 python3.13 python3.10 python3; do
  if command -v "$c" >/dev/null 2>&1 && "$c" -c 'import sys; sys.exit(0 if (3, 10) <= sys.version_info[:2] <= (3, 13) else 1)' 2>/dev/null; then
    PY="$(command -v "$c")"; break
  fi
done
[ -n "$PY" ] || fail "Python 3.10-3.13 is needed (macOS's built-in python3 is too old). Install it with:  brew install python@3.12"
echo "Python $("$PY" -c 'import platform; print(platform.python_version())') ($PY)"

command -v docker >/dev/null 2>&1 || fail "Docker is needed. Install Docker Desktop from https://www.docker.com/products/docker-desktop/"
docker info >/dev/null 2>&1 || fail "Docker is installed but not running. Open Docker Desktop, wait until it says Engine running, then run this again."
docker compose version >/dev/null 2>&1 || fail "Docker Compose v2 is needed (it comes with Docker Desktop)."
echo "Docker $(docker version --format '{{.Server.Version}}' 2>/dev/null)"

step "Checking model files"
missing=""
for f in recognition/model/SegDet.onnx recognition/model/DxpDet.onnx recognition/model/JP.onnx \
         recognition/onnxocr/models/ppocrv4/det/det.onnx recognition/onnxocr/models/ppocrv4/rec/rec.onnx \
         recognition/onnxocr/models/ppocrv4/cls/cls.onnx; do
  [ -f "$ROOT/$f" ] || missing="$missing $f"
done
if [ -n "$missing" ]; then
  echo "Missing:$missing"
  echo "Downloading the models from the GitHub release..."
  tmp="$(mktemp -d)"
  curl -fL --progress-bar -o "$tmp/models.zip" "$MODELS_URL" && unzip -oq "$tmp/models.zip" -d "$ROOT" \
    || fail "Could not get the models. Download mezzo-models-v1.zip from the repo's Releases page and unzip it in $ROOT"
  rm -rf "$tmp"
fi
echo "Models present"

step "Preparing local settings (passwords are generated once and kept in deployment/local/.env)"
"$PY" "$HERE/prepare.py" || fail "prepare.py failed"

step "Starting MariaDB, Redis and Nginx in Docker"
docker compose -f "$HERE/compose.yaml" --env-file "$HERE/.env" up -d --wait \
  || fail "The Docker containers did not start. Is another program using port 13306, 16402 or 18081?"

step "Installing the recognition server's Python packages into .venv"
[ -x "$ROOT/.venv/bin/python" ] || "$PY" -m venv "$ROOT/.venv" || fail "Could not create .venv"
"$ROOT/.venv/bin/python" -m pip install -q --disable-pip-version-check -r "$ROOT/recognition/requirements.txt" \
  || fail "pip install failed (see above)"

if [ "$REBUILD_WEB" = 1 ]; then
  step "Rebuilding the admin console"
  command -v npm >/dev/null 2>&1 || fail "npm is needed for --web. Install Node.js 20 or newer:  brew install node"
  (cd "$ROOT/backend/web" && npm ci --no-audit --no-fund && npm test && npm run build) || fail "Admin console build failed"
fi

step "Building the backend (the first build downloads Maven and the Java libraries, a few minutes)"
(cd "$ROOT/backend" && bash ./mvnw -B -ntp -Dtest='MusicAccessTest,FileNamesTest' -Dsurefire.failIfNoSpecifiedTests=false package) \
  || fail "Backend build failed (the error is above)"

# "exec" makes $! the server itself, not a wrapper shell, so stop.sh stops the right process.
step "Starting the recognition server (port 6000)"
stop_pid "$LOGS/recognition.pid"
(cd "$ROOT/recognition" && exec nohup "$ROOT/.venv/bin/python" MainServer.py > "$LOGS/recognition.log" 2>&1 & echo $! > "$LOGS/recognition.pid")
wait_for_up http://127.0.0.1:6000/health 180 || fail "The recognition server did not start. See $LOGS/recognition.log"
echo "Recognition server is up"

step "Starting the backend (port 18080)"
stop_pid "$LOGS/backend.pid"
CFG_URI="$("$PY" -c 'import pathlib, sys; print(pathlib.Path(sys.argv[1]).resolve().as_uri())' "$HERE/.runtime/application-local.yaml")"
(cd "$ROOT/backend" && exec nohup "$JAVA" -Dloader.path="$ROOT/backend/target/lib" -jar target/ai-music-beat.jar \
  --spring.config.additional-location="$CFG_URI" > "$LOGS/backend.log" 2>&1 & echo $! > "$LOGS/backend.pid")
wait_for_up http://127.0.0.1:18080/api/actuator/health 240 || fail "The backend did not start. See $LOGS/backend.log"
echo "Backend is up"

step "End-to-end check: upload a sample score through the API and wait for the click track"
"$ROOT/.venv/bin/python" "$HERE/check.py" --image "$ROOT/recognition/samples/single-staff-flute.png" \
  || fail "End-to-end check failed. See $LOGS/backend.log and $LOGS/recognition.log"

LAN_IP="$( (ipconfig getifaddr en0 || ipconfig getifaddr en1 || hostname -I | awk '{print $1}') 2>/dev/null | head -1)"
[ -n "$LAN_IP" ] || LAN_IP="<this computer's IP>"
cat <<EOF

Mezzo is running on this computer.
  Admin console   http://localhost:18081   (user admin, password = LOCAL_ADMIN_PASSWORD in deployment/local/.env)
  Backend API     http://localhost:18080/api
  Recognition     http://localhost:6000/health
  Android app     build it pointing at  http://$LAN_IP:18080/api/  (see README)
  Logs            deployment/local/.runtime/logs/
Stop everything:  bash deployment/local/stop.sh
EOF
