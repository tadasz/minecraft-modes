#!/bin/bash
# Gradle su projekto Java 25, pvz.: scripts/gradle.sh runGameTest
set -euo pipefail
source "$(dirname "$0")/env.sh"
cd "$ROOT/mod" && exec ./gradlew "$@"
