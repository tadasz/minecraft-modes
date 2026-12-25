#!/bin/bash
# start.sh [rezimas] - paleidzia serveri (survival, raides, ldk, jura, ispanu). Sustabdyti: konsoleje  stop
# Kintamieji: MEM=8G (atmintis), PORT=25600 (kitas portas, pvz. testams)
set -euo pipefail
source "$(dirname "$0")/env.sh"
select_mode "${1:-}"
[ -f "$DIR/fabric-server.jar" ] || { echo "Pirma: scripts/deploy.sh $MODE"; exit 1; }
cd "$DIR"
[ -f eula.txt ] || echo 'eula=false' > eula.txt
if ! grep -qs '^eula=true' eula.txt; then
  echo "Pirma perskaityk https://aka.ms/MinecraftEULA ir, jei sutinki, faile $DIR/eula.txt pakeisk eula=false i eula=true"
  exit 1
fi
MEM="${MEM:-4G}"
echo "Rezimas: $MODE, portas: $PORT"
exec java "-Xms1G" "-Xmx$MEM" -XX:+UseCompactObjectHeaders -jar fabric-server.jar nogui --port "$PORT"
