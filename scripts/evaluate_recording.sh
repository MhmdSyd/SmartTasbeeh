#!/usr/bin/env bash
# usage: evaluate_recording.sh <templates_dir> <recording.wav> <truth.csv>   (بعد test_core.sh)
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
L="${GRADLE_LIB:-/opt/gradle/lib}"
STD="$(ls "$L"/kotlin-stdlib-[0-9]*.jar | head -1)"
OUT=$(mktemp); trap 'rm -f "$OUT"' EXIT
java -cp "$ROOT/build/core-test:$STD" com.smarttasbeeh.core.EvalCliKt "$1" "$2" > "$OUT"
python3 "$ROOT/training/evaluation/evaluate.py" "$3" "$OUT"
