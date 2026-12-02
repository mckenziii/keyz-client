#!/bin/bash
# usage: tools/gw.sh <gradle args...> -- runs the legacy build's Gradle on JDK 27 with build dirs and caches outside
# the source tree (it is synced by OneDrive). Example: tools/gw.sh :keyz:1.12.2:build
L="$(cd "$(dirname "$0")/.." && pwd)"
export JAVA_HOME='C:\Program Files\Java\jdk-27.0.1.0.3'
cd "$L" && ./gradlew.bat --init-script "$(cygpath -m "$L/tools/init.gradle")" --project-cache-dir "$(cygpath -m "$HOME")/.keyz-legacy-gradle" "$@"
