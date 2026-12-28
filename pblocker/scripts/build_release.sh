#!/usr/bin/env bash
set -euo pipefail

if [ -x "./gradlew" ]; then
  ./gradlew assembleRelease --stacktrace
elif command -v gradle >/dev/null 2>&1; then
  gradle assembleRelease --stacktrace
else
  echo "Gradle not found in PATH."
  exit 1
fi

APK="app/build/outputs/apk/release/app-release.apk"
if [ -f "$APK" ]; then
  echo "=== R8 RELEASE APK READY ==="
  ls -lh "$APK"
  cp "$APK" /sdcard/Download/PBlocker-release.apk 2>/dev/null && \
    echo "Copied to /sdcard/Download/PBlocker-release.apk" || true
fi
