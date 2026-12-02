#!/bin/bash
# usage: jc.sh <version> [source dir] [out dir]
# Direct javac of legacy KeYZ for fast error checks (no Gradle). For 1.8.9 the sources are first run through
# scproc.py (a Stonecutter stand-in) into <out dir>-src. Log: $LOG (default scratchpad/legacy-<version>.log),
# summary next to it (-errsum.txt). Set TAG to keep separate logs per caller (e.g. TAG=render).
T="$(cd "$(dirname "$0")" && pwd)"; S=${S:-$T}
V=${1:-1.12.2}
SRC=${2:-$T/../src/main/java}
OUT=${3:-$HOME/.keyz-legacy-build/jc-$V${TAG:+-$TAG}}
LOG=${LOG:-$S/legacy-$V${TAG:+-$TAG}.log}
P=$HOME/.keyz-legacy-build/$V-paths.txt
CP=$(sed -n 's/^CP=//p' $P); AP=$(sed -n 's/^AP=//p' $P)
rm -rf "$OUT" "$OUT-src"; mkdir -p "$OUT"
if [ "$V" != "1.12.2" ]; then
  python -I $T/scproc.py "$SRC" "$OUT-src" "$V"
  SRC="$OUT-src"
fi
find "$SRC" -name '*.java' | while read -r f; do cygpath -m "$f"; done > "$OUT.files"
cd "$OUT" && "${JAVAC:-$HOME/.jdks/jdk-23.0.2+7/bin/javac.exe}" -J-Xmx2g --release 8 -encoding UTF-8 -nowarn -Xmaxerrs 100000 \
  -cp "$CP" -processorpath "$AP" -d "$(cygpath -m $OUT)" "@$(cygpath -m $OUT.files)" > $LOG 2>&1
echo "javac exit $?"
grep -c '\.java:[0-9]*: error' $LOG
python -I $T/errsum.py $LOG > ${LOG%.log}-errsum.txt
