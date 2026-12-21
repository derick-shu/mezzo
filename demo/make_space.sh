#!/usr/bin/env bash
# Collect the demo and the recognition code into one folder that can be uploaded as a Hugging Face Space.
# Usage: bash demo/make_space.sh OUTPUT_FOLDER
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="${1:?Usage: bash demo/make_space.sh OUTPUT_FOLDER}"
if [ -e "$OUT" ] && [ -n "$(ls -A "$OUT")" ]; then
  echo "$OUT is not empty. Choose a new folder." >&2
  exit 1
fi
mkdir -p "$OUT"
OUT="$(cd "$OUT" && pwd)"
cd "$ROOT"
cp -R demo/app.py demo/click_track.py demo/samples LICENSE "$OUT/"
cat demo/space_header.yml demo/README.md > "$OUT/README.md"
cat recognition/requirements.txt demo/requirements.txt > "$OUT/requirements.txt"
# Only files that are in git, so models, logs and private files are never copied.
git ls-files recognition | grep -v '^recognition/tests/' | while IFS= read -r file; do
  mkdir -p "$OUT/$(dirname "$file")"
  cp "$file" "$OUT/$file"
done
echo "Ready: $OUT"
