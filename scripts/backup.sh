#!/bin/bash
# backup.sh [rezimas] - pasaulio kopija i backups/. Leisk, kai to rezimo serveris sustabdytas.
set -euo pipefail
source "$(dirname "$0")/env.sh"
select_mode "${1:-}"
if lsof -nP -iTCP:"$PORT" -sTCP:LISTEN >/dev/null 2>&1; then echo "Serveris veikia - pirma sustabdyk (stop)."; exit 1; fi
[ -d "$DIR/world" ] || { echo "Pasaulio dar nera."; exit 1; }
mkdir -p "$ROOT/backups"
out="$ROOT/backups/$MODE-$(date +%Y%m%d-%H%M%S).tgz"
tar -czf "$out" -C "$DIR" world
echo "Sukurta: $out"
