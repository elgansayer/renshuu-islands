#!/usr/bin/env bash
# Website <-> Android round trip with a real website backup made from synthetic activity.
#
#   tools/web-roundtrip/run.sh SERIAL [OUT_DIR]        (run from android/)
#
# 1. website_export.js: drives web/dist/index.html in headless Google Chrome, adds synthetic
#    activity (personal island, results, a favourite, a mid-island bookmark) and saves the
#    site's own "Export backup" file. No learner's real backup is used or needed.
# 2. android_roundtrip.py: imports that file on the device through the system file picker,
#    checks the preview, resumes from the bookmark, stops, moves the clock forward a day (adb root,
#    or a `cmd time_detector` telephony time suggestion without root), reopens and continues, then
#    exports a Website backup through the system save dialog.
# 3. website_import.js: imports the app's export into a fresh copy of the website with the
#    site's own Import action and prints what the site restored.
#
# Needs: adb (or ADB=/path/to/adb), python3, node 18+, Google Chrome, network once for
# `npm install playwright-core` into a temporary directory. Nothing is written to web/ or data/.
set -euo pipefail

SERIAL=${1:?usage: run.sh SERIAL [OUT_DIR]}
OUT=${2:-evidence/web-roundtrip}
HERE=$(cd "$(dirname "$0")" && pwd)
mkdir -p "$OUT"
OUT=$(cd "$OUT" && pwd)

NODE_DIR=$(mktemp -d /tmp/ri-playwright.XXXX)
(cd "$NODE_DIR" && npm init -y >/dev/null && npm install --no-audit --no-fund playwright-core@1 >/dev/null)
export NODE_PATH="$NODE_DIR/node_modules"

echo "== 1. website export"
node "$HERE/website_export.js" "$OUT/Renshuu-Islands-backup.json" | tee "$OUT/website-export.txt"

echo "== 2. Android import, resume, next day, export"
set +e
python3 "$HERE/android_roundtrip.py" "$SERIAL" "$OUT/Renshuu-Islands-backup.json" "$OUT"
android_failures=$?
set -e

echo "== 3. website import of the Android export"
set +e
node "$HERE/website_import.js" "$OUT/Renshuu-Islands-backup-from-android.json" "$OUT/site-after-android-import.png" \
  "$OUT/Renshuu-Islands-backup.json" | tee "$OUT/website-import.txt"
website_failures=${PIPESTATUS[0]}
set -e
rm -rf "${NODE_DIR:?}"

echo "Android failures: $android_failures; website round-trip failures: $website_failures"
exit $((android_failures + website_failures))
