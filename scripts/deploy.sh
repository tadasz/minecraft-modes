#!/bin/bash
# deploy.sh [rezimas] - sukompiliuoja to rezimo moda, paleidzia testus, ideda i jo serveri.
set -euo pipefail
source "$(dirname "$0")/env.sh"
select_mode "${1:-}"
"$ROOT/scripts/setup.sh" "$MODE"
(cd "$ROOT/mod" && ./gradlew ":$MODE:build")
name="$MODE"; [ "$MODE" = survival ] && name=musumod
rm -f "$DIR/mods/$name"-[0-9]*.jar
find "$ROOT/mod/$MODE/build/libs" -name "$name-[0-9]*.jar" ! -name '*-sources.jar' -exec cp {} "$DIR/mods/" \;
ls "$DIR/mods"
echo "Jei serveris veikia, paleisk ji is naujo."
