#!/usr/bin/env bash
# Screen-off playback soak test for Renshuu Islands on an emulator or a physical device.
#
#   tools/device-soak.sh [-s SERIAL] [-m MINUTES] [--apk PATH] [--offline] [--doze] [--out DIR]
#
# What it does, using only adb and the app's real UI:
#   1. optionally installs the APK, grants the notification permission (Android 13+);
#   2. optionally turns networking off (--offline) so playback is proven to need no network;
#   3. opens the player, taps Play (finishing onboarding first on a clean install);
#   4. turns the display off with KEYCODE_SLEEP (no screen-wake trick is involved);
#   5. optionally forces Doze (--doze: battery unplugged + deviceidle force-idle);
#   6. every 5 minutes records media_session state + metadata, the foreground service and
#      wake locks, so the log shows the line/island advancing with the screen off;
#   7. after MINUTES wakes the screen, captures dumpsys media_session/audio/power and a
#      screenshot, pauses playback and restores the device settings it changed.
#
# Pass criteria (checked at the end and printed as PASS/FAIL lines):
#   - the session reports state=PLAYING (3) at every sample;
#   - the "Line n/total" or island in the metadata changed during the run;
#   - the app's foreground service is still running at the end.
#
# Requirements: adb on PATH (or ADB=/path/to/adb), python3 on the host.
set -euo pipefail

PKG=com.elgansayer.renshuuislands
ADB=${ADB:-adb}
SERIAL=""
MINUTES=60
APK=""
OFFLINE=0
DOZE=0
OUT=""

while [ $# -gt 0 ]; do
  case "$1" in
    -s) SERIAL=$2; shift 2 ;;
    -m) MINUTES=$2; shift 2 ;;
    --apk) APK=$2; shift 2 ;;
    --offline) OFFLINE=1; shift ;;
    --doze) DOZE=1; shift ;;
    --out) OUT=$2; shift 2 ;;
    -h|--help) sed -n '2,26p' "$0"; exit 0 ;;
    *) echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done

a() { if [ -n "$SERIAL" ]; then "$ADB" -s "$SERIAL" "$@"; else "$ADB" "$@"; fi; }
sh_() { a shell "$@" </dev/null; }
stamp() { date -u +%Y-%m-%dT%H:%M:%SZ; }

[ -n "$OUT" ] || OUT="soak-$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "$OUT"
LOG="$OUT/soak.log"
log() { echo "[$(stamp)] $*" | tee -a "$LOG"; }

log "device: $(sh_ getprop ro.product.model) / Android $(sh_ getprop ro.build.version.release) (SDK $(sh_ getprop ro.build.version.sdk))"
SDK=$(sh_ getprop ro.build.version.sdk | tr -d '\r')

if [ -n "$APK" ]; then log "installing $APK"; a install -r "$APK" >>"$LOG" 2>&1; fi
sh_ pm path "$PKG" >/dev/null || { log "FAIL app $PKG is not installed"; exit 1; }
log "app version: $(sh_ dumpsys package "$PKG" | grep -m1 versionName | tr -d ' \r')"
[ "$SDK" -ge 33 ] && sh_ pm grant "$PKG" android.permission.POST_NOTIFICATIONS 2>/dev/null || true

restore() {
  log "restoring device settings"
  if [ "$DOZE" = 1 ]; then sh_ dumpsys deviceidle unforce >/dev/null 2>&1 || true; sh_ dumpsys battery reset >/dev/null 2>&1 || true; fi
  if [ "$OFFLINE" = 1 ]; then sh_ svc wifi enable >/dev/null 2>&1 || true; sh_ svc data enable >/dev/null 2>&1 || true; fi
}
trap restore EXIT

if [ "$OFFLINE" = 1 ]; then
  log "turning wifi and mobile data off"
  sh_ svc wifi disable || true
  sh_ svc data disable || true
fi

# Tap the first node whose content-desc or text equals one of the given labels.
tap() {
  sh_ uiautomator dump /sdcard/ri-ui.xml >/dev/null 2>&1 || return 1
  a pull /sdcard/ri-ui.xml "$OUT/ui.xml" >/dev/null 2>&1 || return 1
  python3 - "$OUT/ui.xml" "$@" <<'PY' | { read -r x y || exit 1; sh_ input tap "$x" "$y"; }
import re, sys, xml.etree.ElementTree as ET
labels = sys.argv[2:]
root = ET.parse(sys.argv[1]).getroot()
for want in labels:
    for n in root.iter("node"):
        if want in (n.get("content-desc"), n.get("text")):
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds", ""))
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                print((x1 + x2) // 2, (y1 + y2) // 2)
                sys.exit(0)
sys.exit(1)
PY
}

session() { sh_ dumpsys media_session | python3 -c '
import sys
pkg = sys.argv[1]
lines = sys.stdin.read().splitlines()
out, on = [], False
for l in lines:
    s = l.strip()
    if s == "package=" + pkg: on = True
    elif on and s.startswith("package=") and pkg not in s: break
    if on and (s.startswith("state=") or s.startswith("metadata") or s.startswith("active=")): out.append(s)
print(" | ".join(out) if out else "no session for " + pkg)
' "$PKG"; }

log "opening the player"
sh_ input keyevent KEYCODE_WAKEUP
sh_ wm dismiss-keyguard >/dev/null 2>&1 || true
sh_ am start -W -n "$PKG/.MainActivity" --ez open_player true >>"$LOG"
sleep 4
if tap "Start learning" "Continue without both voices"; then log "finished onboarding"; sleep 3; sh_ am start -n "$PKG/.MainActivity" --ez open_player true >/dev/null; sleep 3; fi
tap "Play" || { log "FAIL could not find the Play button"; sh_ screencap -p /sdcard/ri-fail.png; a pull /sdcard/ri-fail.png "$OUT/fail.png" >/dev/null; exit 1; }
sleep 8
log "session after Play: $(session)"
sh_ screencap -p /sdcard/ri-start.png && a pull /sdcard/ri-start.png "$OUT/start.png" >/dev/null

log "display off (KEYCODE_SLEEP)"
sh_ input keyevent KEYCODE_SLEEP
if [ "$DOZE" = 1 ]; then
  sleep 5
  sh_ dumpsys battery unplug
  log "forcing doze: $(sh_ dumpsys deviceidle force-idle | tr -d '\r')"
fi

FAILS=0
END=$(( $(date +%s) + MINUTES * 60 ))
FIRST=""; LAST=""
while :; do
  S=$(session)
  [ -z "$FIRST" ] && FIRST="$S"
  LAST="$S"
  echo "$S" | grep -q 'state=PlaybackState {state=3\|state=PLAYING' || FAILS=$((FAILS + 1))
  log "screen=$(sh_ dumpsys power | grep -m1 -o 'mWakefulness=[A-Za-z]*') idle=$(sh_ dumpsys deviceidle get deep | tr -d '\r') | $S"
  sh_ dumpsys power | grep -i "$PKG\|AudioMix\|ExoPlayer" | head -n 6 >>"$LOG" || true
  [ "$(date +%s)" -ge "$END" ] && break
  sleep $(( END - $(date +%s) < 300 ? END - $(date +%s) : 300 ))
done

log "waking the display and capturing dumpsys"
sh_ input keyevent KEYCODE_WAKEUP
sleep 2
sh_ dumpsys media_session >"$OUT/dumpsys-media_session.txt"
sh_ dumpsys audio >"$OUT/dumpsys-audio.txt"
sh_ dumpsys power >"$OUT/dumpsys-power.txt"
sh_ dumpsys activity services "$PKG" >"$OUT/dumpsys-activity-services.txt"
sh_ screencap -p /sdcard/ri-end.png && a pull /sdcard/ri-end.png "$OUT/end.png" >/dev/null
FGS=$(grep -c 'isForeground=true' "$OUT/dumpsys-activity-services.txt" || true)
if [ "$(sh_ getprop ro.build.version.sdk | tr -d '\r')" -ge 28 ]; then sh_ cmd media_session dispatch pause >/dev/null 2>&1 || true
else sh_ media dispatch pause >/dev/null 2>&1 || true; fi

log "first sample: $FIRST"
log "last sample:  $LAST"
[ "$FAILS" = 0 ] && log "PASS playing at every sample" || log "FAIL $FAILS sample(s) not playing"
[ "$FIRST" != "$LAST" ] && log "PASS metadata advanced during the run" || log "FAIL metadata did not change"
[ "$FGS" -ge 1 ] && log "PASS foreground service running at the end" || log "FAIL no foreground service at the end"
log "evidence in $OUT"
