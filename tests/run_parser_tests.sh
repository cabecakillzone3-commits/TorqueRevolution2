#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/tests/.classes"
rm -rf "$OUT" && mkdir -p "$OUT"
javac -d "$OUT" \
  "$ROOT/app/src/main/java/br/com/torqueevolution/obd/AdapterInfo.java" \
  "$ROOT/app/src/main/java/br/com/torqueevolution/obd/ObdResponseParser.java" \
  "$ROOT/app/src/main/java/br/com/torqueevolution/obd/DtcCatalog.java" \
  "$ROOT/app/src/main/java/br/com/torqueevolution/data/J1939FrameParser.java" \
  "$ROOT/tests/ParserSmokeTest.java"
java -cp "$OUT" ParserSmokeTest
