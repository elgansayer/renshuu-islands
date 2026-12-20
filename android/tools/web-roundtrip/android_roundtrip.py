#!/usr/bin/env python3
"""Acceptance journey 5 and the "stop, reopen tomorrow, continue" step on a device, through the real UI.

    python3 tools/web-roundtrip/android_roundtrip.py SERIAL BACKUP.json OUT_DIR

Run from android/. BACKUP.json must be a backup exported by the website (see run.sh, which makes
one from synthetic activity). The script:

  1. clears the app's data, pushes the file to /sdcard/Download and opens Backup & restore;
  2. picks the file with the system file picker (Storage Access Framework) and checks that the
     preview counts and bookmark match the file;
  3. imports, then checks the Islands screen ("Continue where you stopped", the personal island)
     and that the source file on the device is byte-identical afterwards; exports the personal
     island for Anki and as an island pack and compares both with the website's own exports
     (they differ only in the app name: Shima Sanpo here, Renshuu Islands on the website);
  4. taps Resume audio and checks the media session is playing the bookmarked sentence;
  5. pauses, force-stops the app, moves the device clock forward one day, reopens the app and
     checks that it continues from the same sentence, then restores the clock. With `adb root`
     the clock is set with `date`. Without root (Google Play images), a telephony time
     suggestion is injected with `cmd time_detector`, which automatic time detection accepts.
     If neither works, the clock change is reported as SKIPPED and only a same-day reopen is
     checked;
  6. exports a Website backup through the system save dialog and pulls it to OUT_DIR, so that
     run.sh can import it into the website;
  7. imports spec/island-pack/examples/kanapanel.json with Import an island pack and checks the
     report and the new islands.

Every check prints PASS or FAIL; the exit code is the number of failures. Only synthetic data is used.
"""
import json
import os
import re
import sqlite3
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.elgansayer.shimasanpo"
serial, backup, out = sys.argv[1], sys.argv[2], sys.argv[3]
ADB = [os.environ.get("ADB", "adb"), "-s", serial]
os.makedirs(out, exist_ok=True)
failures = 0
log_lines = []


def log(msg):
    line = time.strftime("[%H:%M:%S] ") + msg
    print(line, flush=True)
    log_lines.append(line)


def check(ok, what):
    global failures
    log(("PASS " if ok else "FAIL ") + what)
    if not ok:
        failures += 1
    return ok


def sh(*a):
    return subprocess.run(ADB + list(a), capture_output=True, text=True, errors="replace").stdout


def device_epoch():
    out = sh("shell", "date", "+%s").strip()
    return int(out) if out.isdigit() else 0


def suggest_time(epoch_s):
    """Without root: offer a telephony time to automatic time detection (Android 12 and later)."""
    up = sh("shell", "cat", "/proc/uptime").split()
    if not up:
        return False
    elapsed = int(float(up[0]) * 1000)  # /proc/uptime counts deep sleep, like elapsedRealtime
    out = sh("shell", "cmd", "time_detector", "suggest_telephony_time", "--slot_index", "0",
             "--elapsed_realtime", str(elapsed), "--unix_epoch_time", str(int(epoch_s * 1000)))
    time.sleep(2)
    return "injected" in out


def nodes():
    sh("shell", "uiautomator", "dump", "/sdcard/ri-rt.xml")
    raw = sh("exec-out", "cat", "/sdcard/ri-rt.xml")
    try:
        return list(ET.fromstring(raw[raw.index("<?xml"):]).iter("node"))
    except Exception:
        return []


def centre(n):
    x1, y1, x2, y2 = map(int, re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds")).groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def texts():
    return [n.get("text") or n.get("content-desc") for n in nodes() if n.get("text") or n.get("content-desc")]


def tap(label, tries=4, scroll=False, bottom=False, top=False):
    for _ in range(tries):
        hits = [centre(n) for n in nodes() if label in (n.get("text"), n.get("content-desc"))]
        if hits:
            x, y = max(hits, key=lambda p: p[1]) if bottom else min(hits, key=lambda p: p[1]) if top else hits[0]
            sh("shell", "input", "tap", str(x), str(y))
            time.sleep(2.2)
            return True
        if scroll:
            sh("shell", "input", "swipe", "500", "1500", "500", "700", "300")
        time.sleep(1.2)
    return False


def shot(name):
    sh("shell", "screencap", "-p", "/sdcard/ri-rt.png")
    subprocess.run(ADB + ["pull", "/sdcard/ri-rt.png", os.path.join(out, name + ".png")], capture_output=True)


def session():
    """(state number, description) of the app's media session."""
    on, state, desc = False, "?", "?"
    for l in sh("shell", "dumpsys", "media_session").splitlines():
        s = l.strip()
        if s == "package=" + PKG:
            on = True
        elif on and s.startswith("package=") and PKG not in s:
            break
        if on:
            m = re.search(r"state=PlaybackState \{state=(?:\w+\()?(\d+)", s)
            if m:
                state = m.group(1)
            m = re.search(r"metadata: ?size=\d+, description=(.*), null$", s)
            if m:
                desc = m.group(1)
    return state, desc


def media(key):
    sdk = int(sh("shell", "getprop", "ro.build.version.sdk").strip() or 0)
    if sdk >= 28:
        sh("shell", "cmd", "media_session", "dispatch", key)
    else:
        sh("shell", "media", "dispatch", key)


def sha(path_on_device):
    return sh("shell", "sha256sum", path_on_device).split(" ")[0].strip()


# Expected values come from the backup file itself and the bundled course database.
data = json.loads(open(backup, encoding="utf-8-sig").read())
bookmark = data["walk"]["id"]
db = sqlite3.connect("app/build/generated/contentAssets/content/content.db")
row = db.execute("select island_id, tts_text, english from sentences where id=?", (bookmark,)).fetchone()
island_title = db.execute("select name from units where id=?", (row[0],)).fetchone()[0] if row else None
line_no = int(bookmark.rsplit("-", 1)[1])
custom_names = [i["name"] for i in data.get("customIslands", [])]
log(f"device: {sh('shell', 'getprop', 'ro.product.model').strip()} / Android {sh('shell', 'getprop', 'ro.build.version.release').strip()}")
log(f"backup: {os.path.basename(backup)} bookmark={bookmark} ({row[2] if row else '?'}) island={island_title} custom={custom_names}")

# 1. Clean app data and stage the website file where the picker can see it.
sh("shell", "pm", "clear", PKG)
remote = "/sdcard/Download/" + os.path.basename(backup)
sh("push", backup, remote)
sh("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file://" + remote)
before = sha(remote)
sh("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
time.sleep(5)
tap("Start learning") or tap("Continue without both voices")
tap("More", bottom=True)
check(tap("Backup & restore", scroll=True), "Backup & restore opens")
check(tap("Choose a file"), "Choose a file opens the system picker")
time.sleep(2)

# 2. System picker: the file, or Downloads in the roots drawer.
name = os.path.basename(backup)
if not tap(name, tries=1):
    tap("Show roots", tries=2)
    tap("Downloads", tries=2)
    check(tap(name), "picker lists the website backup in Downloads")
time.sleep(2)
preview = texts()
shot("1-preview")
log("preview: " + " | ".join(t for t in preview if t)[:900])
def count(label):
    try:
        return preview[preview.index(label) + 1]
    except (ValueError, IndexError):
        return None
check("Check before importing" in preview, "preview is shown before anything changes")
check(count("Personal islands") == str(len(data.get("customIslands", []))), f"preview personal islands = {len(data.get('customIslands', []))}")
check(count("Personal sentences") == str(len(data.get("customSentences", []))), f"preview personal sentences = {len(data.get('customSentences', []))}")
check(count("Progress records") == str(len(data["progress"].get("records", {}))), f"preview progress records = {len(data['progress'].get('records', {}))}")
check(count("Favourites") == str(len(data.get("favorites", []))), f"preview favourites = {len(data.get('favorites', []))}")
check(bool(row) and ("Bookmark: " + row[2]) in preview, "preview bookmark is the website's sentence")

# 3. Import and check the result.
check(tap("Import"), "Import tapped")
time.sleep(3)
after = texts()
check(any(t.startswith("pre-import-") for t in after if t), "a safety backup was made before the import")
check(sha(remote) == before, "the source file is unchanged (SHA-256)")
tap("Islands", bottom=True)
time.sleep(2)
islands = texts()
shot("2-islands-after-import")
card = next((t for t in islands if t and t.startswith(f"N") and f"Line {line_no} ·" in t), "")
check("Continue where you stopped" in islands and island_title in islands and row[2] in card,
      f"Islands shows Continue: {island_title}, line {line_no}")
tap("My islands")
mine = texts()
check(all(n in mine for n in custom_names), f"My islands lists {custom_names}")

# 3b. The personal island's Anki file and island pack, saved through the system dialog, must match
#     the website's. The app writes Shima-Sanpo-* files and names itself Shima Sanpo; the website is
#     still Renshuu Islands. Both use the pack app id renshuu-islands, so only the name may differ:
#     the Anki file byte for byte apart from the deck prefix, the pack as JSON apart from
#     exportedAt and app.name.
APP_NAME, WEB_NAME = "Shima Sanpo", "Renshuu Islands"


def pull_export(menu_item, app_name, web_name):
    sh("shell", "rm", "-f", "/sdcard/Download/" + app_name)  # this script's own output from an earlier run
    tap("More", top=True)
    if not check(tap(menu_item), f"island menu offers {menu_item}"):
        return None, None
    time.sleep(2)
    tap("SAVE") or tap("Save")
    time.sleep(3)
    app_file, web_file = os.path.join(out, "android-" + app_name), os.path.join(out, "website-" + web_name)
    subprocess.run(ADB + ["pull", "/sdcard/Download/" + app_name, app_file], capture_output=True)
    if not (os.path.exists(app_file) and os.path.exists(web_file)):
        check(False, f"{app_name} saved and the website's {web_name} present")
        return None, None
    a, w = open(app_file, "rb").read(), open(web_file, "rb").read()
    log(f"{app_name}: app {len(a)} bytes, website {len(w)} bytes")
    return a, w

if data.get("customIslands"):
    cid = data["customIslands"][0]["id"]
    tap(custom_names[0])
    a, w = pull_export("Export for Anki", f"Shima-Sanpo-{cid}.anki.txt", f"Renshuu-Islands-{cid}.anki.txt")
    if a is not None:
        deck = lambda name: ("\t" + name + "::").encode()
        check(deck(APP_NAME) in a and a.replace(deck(APP_NAME), deck(WEB_NAME)) == w,
              "Anki file is byte-identical to the website's export of the same island apart from the app name in the deck")
    a, w = pull_export("Export island pack", f"Shima-Sanpo-{cid}.island-pack.json", f"Renshuu-Islands-{cid}.island-pack.json")
    if a is not None:
        pa, pw = json.loads(a), json.loads(w)
        same_app = pa["app"] == {"id": "renshuu-islands", "name": APP_NAME} and pw["app"] == {"id": "renshuu-islands", "name": WEB_NAME}
        for p in (pa, pw):
            p.pop("app"); p.pop("exportedAt", None)
        check(not a.startswith(b"\xef\xbb\xbf") and same_app and pa == pw,
              "island pack matches the website's export of the same island (no BOM; same app id; same JSON apart from exportedAt and app name)")
    tap("Islands", bottom=True)
    time.sleep(2)

# 4. Resume audio from the imported bookmark (the card is at the top of the Islands screen).
for _ in range(4):
    sh("shell", "input", "swipe", "500", "700", "500", "1600", "200")
time.sleep(1)
check(tap("Resume audio"), "Resume audio tapped")
time.sleep(5)
state, desc = session()
log(f"session after resume: state={state} {desc}")
check(state == "3" and desc.split(", ")[0] in (row[1], row[2]), "playing the bookmarked sentence")
media("pause")
time.sleep(2)
state, desc = session()
stopped_at = desc.rsplit(", ", 1)[0]
log(f"paused at: {desc}")
db_rows = db.execute("select id, tts_text, english from sentences where island_id=?", (row[0],)).fetchall()
stop_line = next((r for r in db_rows if stopped_at in (r[1], r[2])), None)
log(f"bookmark when stopped: {stop_line[0] if stop_line else '?'}")

# 5. Stop, reopen tomorrow, continue.
sh("shell", "am", "force-stop", PKG)
time.sleep(1)
check(sh("shell", "pidof", PKG).strip() == "", "app process stopped")
sh("root")
subprocess.run(ADB + ["wait-for-device"], capture_output=True)
time.sleep(3)
rooted = sh("shell", "id").startswith("uid=0")
clock = None
clock_before = device_epoch()
if rooted:
    sh("shell", "settings", "put", "global", "auto_time", "0")
    sh("shell", "date", time.strftime("%m%d%H%M%Y.%S", time.gmtime(time.time() + 86400)))
    clock = "date (adb root)"
elif sh("shell", "settings", "get", "global", "auto_time").strip() == "1" and suggest_time(time.time() + 86400):
    clock = "telephony time suggestion (no root)"
moved = clock is not None and device_epoch() - clock_before > 23 * 3600
if moved:
    when = "next day"
    log(f"device clock moved to {sh('shell', 'date').strip()} with {clock}")
else:
    when = "reopen"
    log("SKIPPED moving the clock to the next day: neither adb root nor a time suggestion worked "
        "on this device, so only a same-day reopen is checked here")
sh("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
time.sleep(5)
tap("Islands", bottom=True)
nxt = texts()
shot("3-reopen-islands")
card = next((t for t in nxt if t and "Line " in t and " · " in t and t.startswith("N")), "")
log(f"{when} card: " + card)
check("Continue where you stopped" in nxt and bool(stop_line) and stop_line[2] in card, f"{when}: Continue shows the line where playback stopped")
check(not (card.startswith("N5 · Line 1 ·") and not bookmark.startswith("n5-")), f"{when}: did not restart at N5")
tap("Resume audio")
time.sleep(5)
state, desc = session()
log(f"{when} session: state={state} {desc}")
check(state == "3" and bool(stop_line) and desc.split(", ")[0] in (stop_line[1], stop_line[2]), f"{when}: continues the same sentence")
media("pause")
time.sleep(1)
if clock is not None:
    if rooted:
        sh("shell", "date", time.strftime("%m%d%H%M%Y.%S", time.gmtime()))
        sh("shell", "settings", "put", "global", "auto_time", "1")
    else:
        suggest_time(time.time())
    log("device clock restored to " + sh("shell", "date").strip())
    check(abs(device_epoch() - time.time()) < 120, "device clock is back to the real time")

# 6. Website-format export through the system save dialog.
export_name = "Renshuu-Islands-backup-from-android.json"
sh("shell", "rm", "-f", "/sdcard/Download/" + export_name)  # this script's own output from an earlier run
tap("More", bottom=True)
tap("Backup & restore", scroll=True)
check(tap("Website backup"), "Website backup opens the save dialog")
time.sleep(2)
export_name = "Renshuu-Islands-backup-from-android.json"
for n in nodes():
    if n.get("class") == "android.widget.EditText":
        x, y = centre(n)
        sh("shell", "input", "tap", str(x), str(y))
        time.sleep(1)
        sh("shell", "input", "keyevent", "KEYCODE_MOVE_END")
        for _ in range(45):
            sh("shell", "input", "keyevent", "KEYCODE_DEL")
        sh("shell", "input", "text", export_name)
        break
time.sleep(1)
tap("SAVE") or tap("Save")
time.sleep(3)
pulled = os.path.join(out, export_name)
subprocess.run(ADB + ["pull", "/sdcard/Download/" + export_name, pulled], capture_output=True)
check(os.path.exists(pulled) and open(pulled, "rb").read(3) == b"\xef\xbb\xbf", "export saved (UTF-8 BOM, website format)")
after = sha(remote)
log(f"website file SHA-256 before import {before[:12]}, after export {after[:12]}")
check(after == before, "the website file is still unchanged after the export")

# 7. The island pack spec's KanaPanel example through the system picker: after the website export, so
#    the website import above still sees exactly the backup's islands.
pack = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "spec", "island-pack", "examples", "kanapanel.json")
pack_remote = "/sdcard/Download/kanapanel.island-pack.json"
sh("push", pack, pack_remote)
sh("shell", "touch", pack_remote)  # adb push keeps the old file time; the picker lists newest first
sh("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file://" + pack_remote)
if check(tap("Import an island pack", scroll=True), "Import an island pack opens the system picker"):
    time.sleep(2)
    if not tap(os.path.basename(pack_remote), tries=1):
        tap("Show roots", tries=2)
        tap("Downloads", tries=2)
        check(tap(os.path.basename(pack_remote)), "picker lists the island pack in Downloads")
    time.sleep(3)
    seen = texts()
    if not any(t and t.startswith("Island pack imported") for t in seen):
        sh("shell", "input", "swipe", "500", "1500", "500", "900", "300")
        seen += texts()
    shot("4-island-pack-imported")
    log("after pack import: " + " | ".join(t for t in seen if t and ("pack" in t or "skipped" in t))[:600])
    check(any(t and t.startswith("Island pack imported: 2 new islands, 3 sentences. 1 skipped.") for t in seen),
          "island pack import reports 2 new islands, 3 sentences, 1 skipped")
    tap("Islands", bottom=True)
    # The Islands tab restores its saved screens; after step 4 that is the Player, which Back closes.
    if not tap("My islands", tries=2):
        sh("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(2)
        tap("My islands")
    mine = texts()
    for _ in range(3):  # the second island can sit below the fold
        if "Wind & Trees" in mine:
            break
        sh("shell", "input", "swipe", "500", "1500", "500", "800", "300")
        time.sleep(1.2)
        mine += texts()
    check("ほしの まち" in mine and "Wind & Trees" in mine, "My islands lists the KanaPanel islands")
sh("shell", "rm", "-f", pack_remote)
log(f"done: {failures} failure(s)")
open(os.path.join(out, "android-roundtrip.txt"), "w").write("\n".join(log_lines) + "\n")
sys.exit(failures)
