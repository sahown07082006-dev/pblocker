#!/usr/bin/env bash
set -euo pipefail
echo "=== PBlocker Build Verification ==="
if [ -x "./gradlew" ]; then
  ./gradlew assembleDebug --stacktrace
elif command -v gradle >/dev/null 2>&1; then
  gradle assembleDebug --stacktrace
else
  echo "Neither ./gradlew nor gradle found in PATH."
  echo "Use SmartIDE's Run/Build button directly, or run gradle from your SDK path."
  exit 1
fi
APK="app/build/outputs/apk/debug/app-debug.apk"
if [ -f "$APK" ]; then
  echo "=== SUCCESS ==="
  ls -lh "$APK"
fi
