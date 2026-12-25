# Naudoja kiti skriptai: projekto Java ir pasirinktas rezimas
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT/versions.env"
# Pagrindinis aplankas (git worktree atveju - ne tas pats kaip ROOT)
MAIN="$ROOT"
if common="$(git -C "$ROOT" rev-parse --path-format=absolute --git-common-dir 2>/dev/null)"; then MAIN="$(dirname "$common")"; fi
TOOLS="$ROOT/tools"
[ -x "$MAIN/tools/jdk/Contents/Home/bin/java" ] && TOOLS="$MAIN/tools"
export JAVA_HOME="$TOOLS/jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"

# Nustato MODE, DIR (serverio aplankas) ir PORT
select_mode() {
  MODE="${1:-survival}"
  case "$MODE" in
    survival) DIR="$ROOT/server"; default_port=25565 ;;
    raides) DIR="$ROOT/servers/raides"; default_port=25566 ;;
    ldk) DIR="$ROOT/servers/ldk"; default_port=25567 ;;
    jura) DIR="$ROOT/servers/jura"; default_port=25568 ;;
    ispanu) DIR="$ROOT/servers/ispanu"; default_port=25569 ;;
    *) echo "Nezinomas rezimas: $MODE (yra: survival raides ldk jura ispanu)"; exit 1 ;;
  esac
  PORT="${PORT:-$default_port}"
}
