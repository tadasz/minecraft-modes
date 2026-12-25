#!/bin/bash
# setup.sh [rezimas] - Java 25, Fabric serveris ir modai is mod/<rezimas>/server-mods.txt. Saugu kartoti.
set -euo pipefail
source "$(dirname "$0")/env.sh"
select_mode "${1:-}"
mkdir -p "$DIR/mods"
if [ ! -x "$JAVA_HOME/bin/java" ]; then
  if [ "$(uname -sm)" != "Darwin arm64" ]; then
    echo "Sie skriptai skirti Mac su Apple procesoriumi. Kitur: docs/vadovai/README.md"; exit 1
  fi
  echo "Siunciu Java 25..."
  mkdir -p "$TOOLS/jdk"
  curl -fL --retry 3 -sS -o "$TOOLS/jdk.tgz" "$JDK_URL"
  echo "$JDK_SHA256  $TOOLS/jdk.tgz" | shasum -a 256 -c -
  tar -xzf "$TOOLS/jdk.tgz" -C "$TOOLS/jdk" --strip-components 1
  rm "$TOOLS/jdk.tgz"
fi
if [ ! -f "$DIR/fabric-server.jar" ]; then
  curl -fL --retry 3 -sS -o "$DIR/fabric-server.jar" \
    "https://meta.fabricmc.net/v2/versions/loader/$MC_VERSION/$FABRIC_LOADER/$FABRIC_INSTALLER/server/jar"
fi
grep -vE '^[[:space:]]*(#|$)' "$ROOT/mod/$MODE/server-mods.txt" | while read -r m; do
  python3 -I "$ROOT/scripts/get_mod.py" "${m%%=*}" "${m#*=}" "$MC_VERSION" "$DIR/mods"
done
if [ ! -f "$DIR/server.properties" ]; then
  sed "s/^motd=.*/motd=Musu serveris: $MODE/" "$ROOT/scripts/server.properties.default" > "$DIR/server.properties"
fi
# Leidziami zaidejai, administratoriai ir jau duotas EULA sutikimas perimami is survival serverio
for f in whitelist.json ops.json eula.txt; do
  if [ ! -f "$DIR/$f" ] && [ -f "$MAIN/server/$f" ]; then cp "$MAIN/server/$f" "$DIR/$f"; fi
done
echo "$MODE paruostas: $DIR"
