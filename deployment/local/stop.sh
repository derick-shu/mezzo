#!/usr/bin/env bash
# Stop the local Mezzo stack started by setup.sh. The database and uploaded files are kept.
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOGS="$HERE/.runtime/logs"
for name in backend recognition; do
  if [ -f "$LOGS/$name.pid" ]; then
    kill "$(cat "$LOGS/$name.pid")" 2>/dev/null && echo "Stopped the $name"
    rm -f "$LOGS/$name.pid"
  fi
done
if [ -f "$HERE/.env" ]; then
  docker compose -f "$HERE/compose.yaml" --env-file "$HERE/.env" stop && echo "Stopped MariaDB, Redis and Nginx (data kept)"
fi
