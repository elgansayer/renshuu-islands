#!/usr/bin/env bash
# Builds the debug APK and installs it over adb on the connected phone or emulator, then opens it.
#
#   ./install.sh            one device attached
#   ./install.sh SERIAL     several attached (serials from `adb devices`)
#
# Needs JDK 21 and the Android SDK (ANDROID_HOME, or sdk.dir in android/local.properties).
# Reinstalling keeps the app's data. If adb reports INSTALL_FAILED_UPDATE_INCOMPATIBLE, a copy
# signed with another key is installed; `adb uninstall com.elgansayer.renshuuislands` removes it
# and its data.
set -euo pipefail
cd "$(dirname "$0")/android"

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$sdk" ] && [ -f local.properties ]; then
  sdk=$(sed -n 's/^sdk\.dir=//p' local.properties)
fi
adb=adb
if [ -n "$sdk" ] && [ -x "$sdk/platform-tools/adb" ]; then adb="$sdk/platform-tools/adb"; fi
if [ -n "${1:-}" ]; then export ANDROID_SERIAL="$1"; fi

./gradlew -q assembleDebug
"$adb" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb" shell am start -n com.elgansayer.renshuuislands/.MainActivity >/dev/null
echo "Installed and opened Renshuu Islands on ${ANDROID_SERIAL:-$("$adb" get-serialno)}."
