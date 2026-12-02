#!/bin/bash
# usage: tools/selftest.sh <1.12.2|1.8.9> [extra gradle args, e.g. -PglobalChatUrl=ws://127.0.0.1:8787/ws]
# Runs KeYZ's self-test in the dev client (muted, GUI scale 2, fresh KeYZ config) and prints the report. The game
# folder is ~/.keyz-legacy-build/<version>/run (report: selftest-report.txt, screenshots in screenshots/).
L="$(cd "$(dirname "$0")/.." && pwd)"
V=$1; shift
R=$HOME/.keyz-legacy-build/$V/run
mkdir -p "$R"
rm -rf "$R/KeYZ Client" "$R/selftest-report.txt" "$R/screenshots/selftest-"*.png "$R/saves/KeYZSelfTest"*
LOG=$HOME/.keyz-legacy-build/selftest-$V.log
timeout 1200 "$L/tools/gw.sh" ":keyz:$V:runClient" -Pselftest "$@" > "$LOG" 2>&1
echo "gradle exit $? (log $LOG)"
cat "$R/selftest-report.txt" 2>/dev/null || { echo "no report"; grep -E 'Exception|Error|FAIL' "$LOG" | head -40; }
