#!/bin/sh
set -eu
cd "$(dirname "$0")"
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
prefix=""
if [ "$(uname -s)" = Darwin ] && command -v brew >/dev/null 2>&1; then
  prefix=$(brew --prefix)
  if [ -z "${JAVA_HOME:-}" ]; then
    for jdk in openjdk@21 openjdk@17 openjdk; do
      candidate="$prefix/opt/$jdk/libexec/openjdk.jdk/Contents/Home"
      if [ -x "$candidate/bin/javac" ]; then
        export JAVA_HOME="$candidate"
        break
      fi
    done
  fi
fi
tools="$ANDROID_HOME/build-tools/36.0.0"
platform="$ANDROID_HOME/platforms/android-36/android.jar"
if [ ! -x "$tools/apksigner" ] || [ ! -f "$platform" ] || [ ! -x "$ANDROID_HOME/platform-tools/adb" ]; then
  sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
  if [ ! -x "$sdkmanager" ]; then
    sdkmanager=$(command -v sdkmanager || true)
  fi
  if [ -z "$sdkmanager" ] && [ -n "$prefix" ]; then
    sdkmanager="$prefix/share/android-commandlinetools/cmdline-tools/latest/bin/sdkmanager"
    if [ ! -x "$sdkmanager" ]; then
      echo "Installing Android command-line tools with Homebrew…"
      brew install --cask android-commandlinetools
      sdkmanager=$(command -v sdkmanager || echo "$sdkmanager")
    fi
  fi
  if [ ! -x "$sdkmanager" ]; then
    echo "Missing SDK command-line tools. See README.md for setup." >&2
    exit 1
  fi
  echo "Installing SDK packages in $ANDROID_HOME. Review any Android license prompts."
  mkdir -p "$ANDROID_HOME"
  "$sdkmanager" --sdk_root="$ANDROID_HOME" 'platform-tools' 'platforms;android-36' 'build-tools;36.0.0'
  if [ ! -x "$tools/apksigner" ] || [ ! -f "$platform" ]; then
    echo "SDK setup incomplete. Check the license prompts and download errors above." >&2
    exit 1
  fi
fi
./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
apk=app/build/outputs/apk/debug/app-debug.apk
"$tools/apksigner" verify --verbose "$apk"
cp "$apk" Sportzzz-debug.apk
shasum -a 256 Sportzzz-debug.apk
