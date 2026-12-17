#!/bin/sh
set -eu
cd "$(dirname "$0")"
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
if [ ! -s Sportzzz-debug.apk ]; then
  ./build-debug.sh
else
  echo "Sharing the existing Sportzzz-debug.apk. Run ./build-debug.sh first for a fresh build."
  "$ANDROID_HOME/build-tools/36.0.0/apksigner" verify Sportzzz-debug.apk
fi
exec python3 share_apk.py
