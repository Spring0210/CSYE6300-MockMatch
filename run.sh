#!/usr/bin/env bash
# Builds and runs MockMatch with only a JDK (no Maven needed).
#   ./run.sh           interactive menu with sample data
#   ./run.sh --demo    scripted walkthrough of all Milestone 1 features
#   ./run.sh --empty   interactive menu without sample data
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p out
javac --release 17 -d out $(find src/main/java -name '*.java')
java -cp out com.mockmatch.app.Main "$@"
