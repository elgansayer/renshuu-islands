#!/usr/bin/env bash
# Headset-style media key check for Renshuu Islands, with the display off.
#
#   tools/media-keys.sh [-s SERIAL] [--out FILE]
#
# The app must already have a lesson loaded (for example after tools/device-soak.sh, or after
# pressing Play once). Keys are sent with `cmd media_session dispatch`, which goes through the
# system's media button routing, the same path a wired or Bluetooth headset button takes. This
# is different from the instrumented test, which drives the session through a MediaController.
# On Android 8 to 8.1, which have no `cmd media_session`, the older `media dispatch` is used.
#
# Checks, printed as PASS/FAIL:
#   - play starts playback with the display off;
#   - pause in the answer gap stops it, and after 30 s it is still paused on the same sentence
#     (no auto-resume);
#   - play resumes on the same sentence;
#   - next moves to another sentence and keeps playing;
#   - previous within 3 s of a sentence's start goes back one sentence;
#   - previous later in a sentence restarts that sentence.
set -euo pipefail

PKG=com.elgansayer.renshuuislands
ADB=${ADB:-adb}
SERIAL=""
OUT=""
while [ $# -gt 0 ]; do
  case "$1" in
    -s) SERIAL=$2; shift 2 ;;
    --out) OUT=$2; shift 2 ;;
    *) echo "unknown option $1" >&2; exit 2 ;;
  esac
done
A=("$ADB"); [ -n "$SERIAL" ] && A+=(-s "$SERIAL")
sh_() { "${A[@]}" shell "$@"; }
[ -n "$OUT" ] && { mkdir -p "$(dirname "$OUT")"; exec > >(tee "$OUT") 2>&1; }

# Prints "STATE<TAB>DESCRIPTION" for the app's session, e.g. "3<TAB>私は医者です。, Listen".
now() { sh_ dumpsys media_session | python3 -c '
import re, sys
pkg = sys.argv[1]; on = False; state = desc = "?"
for l in sys.stdin.read().splitlines():
    s = l.strip()
    if s == "package=" + pkg: on = True
    elif on and s.startswith("package=") and pkg not in s: break
    if on:
        m = re.search(r"state=PlaybackState \{state=(?:\w+\()?(\d+)", s)
        if m: state = m.group(1)
        m = re.search(r"metadata: ?size=\d+, description=(.*), null$", s)
        if m: desc = m.group(1)
print(state + "\t" + desc)
' "$PKG"; }
log() { echo "[$(date -u +%H:%M:%S)] $*"; }
fails=0
check() { if [ "$1" = 1 ]; then log "PASS $2"; else log "FAIL $2"; fails=$((fails + 1)); fi; }
SDK=$(sh_ getprop ro.build.version.sdk | tr -d '\r')
# Android 9+ has `cmd media_session dispatch`; Android 8 to 8.1 have the older `media dispatch`.
# Both hand the key to the system media session service, which routes it to the media button
# session. (`input keyevent` is not used: on a device with no lock screen it reaches the app
# window first, which drops the key-down while the display is off.)
key() {
  if [ "${SDK:-0}" -ge 28 ]; then sh_ cmd media_session dispatch "$1" >/dev/null
  else sh_ media dispatch "$1" >/dev/null; fi
}
state() { cut -f1 <<<"$1"; }
text() { cut -f2 <<<"$1" | sed 's/, [^,]*$//'; }   # sentence without the phase label

log "device: $(sh_ getprop ro.product.model | tr -d '\r') / Android $(sh_ getprop ro.build.version.release | tr -d '\r')"
sh_ input keyevent KEYCODE_SLEEP; sleep 2
log "display: $(sh_ dumpsys power | grep -o 'mWakefulness=[A-Za-z]*' | head -1)"

key play; sleep 6
s=$(now); log "after play: $s"
check "$([ "$(state "$s")" = 3 ] && echo 1)" "play starts playback with the display off"

# Wait for the English prompt ("Say it in Japanese"), let the prompt finish, then pause inside
# the answer gap, like a learner who stops to think.
# Wait for the start of a prompt (leave any prompt already playing first).
for _ in $(seq 1 60); do
  case "$(now)" in *", Say it in Japanese") sleep 0.5 ;; *) break ;; esac
done
for _ in $(seq 1 80); do
  case "$(now)" in *", Say it in Japanese") break ;; esac
  sleep 0.3
done
sleep 2.5
key pause; sleep 1
p=$(now); log "after pause: $p"
check "$([ "$(state "$p")" = 2 ] && echo 1)" "pause stops playback"
sleep 30
w=$(now); log "30 s later: $w"
check "$([ "$(state "$w")" = 2 ] && [ "$(text "$w")" = "$(text "$p")" ] && echo 1)" "still paused on the same sentence after 30 s (no auto-resume)"

key play; sleep 0.5
r=$(now); log "after play: $r"
check "$([ "$(state "$r")" = 3 ] && [ "$(text "$r")" = "$(text "$p")" ] && echo 1)" "play resumes the same sentence"

key next; sleep 1
n=$(now); log "after next: $n"
check "$([ "$(state "$n")" = 3 ] && [ "$(text "$n")" != "$(text "$r")" ] && echo 1)" "next moves to another sentence and keeps playing"

# Like most players, previous within the first 3 s of a sentence goes back one sentence;
# later it restarts the current sentence.
key previous; sleep 1
b=$(now); log "after previous (within 3 s): $b"
check "$([ "$(state "$b")" = 3 ] && [ "$(text "$b")" != "$(text "$n")" ] && echo 1)" "previous within 3 s goes back a sentence and keeps playing"

key next; sleep 1
n2=$(now); log "after next: $n2"
sleep 4
key previous; sleep 1
b2=$(now); log "after previous (after 4 s): $b2"
check "$([ "$(state "$b2")" = 3 ] && [ "$(text "$b2")" = "$(text "$n2")" ] && echo 1)" "previous after 3 s restarts the same sentence"

key pause; sleep 1
sh_ input keyevent KEYCODE_WAKEUP
log "done: $fails failure(s)"
exit $((fails > 0))
