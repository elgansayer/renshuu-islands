#!/usr/bin/env python3
"""Tap through every main screen of an installed build with adb + uiautomator and report crashes.

Used to smoke-test the minified release build, which the instrumented tests (debug only) do not
cover. Usage: tools/ui-walk.py SERIAL [--shots DIR]
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

ADB = os.environ.get("ADB", "adb")
PKG = "com.elgansayer.renshuuislands"
serial = sys.argv[1]
shots = sys.argv[sys.argv.index("--shots") + 1] if "--shots" in sys.argv else None


def adb(*args, check=False):
    return subprocess.run([ADB, "-s", serial, *args], capture_output=True, text=True, errors="replace", check=check).stdout


def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/ri-walk.xml")
    raw = adb("exec-out", "cat", "/sdcard/ri-walk.xml")
    try:
        return list(ET.fromstring(raw[raw.index("<?xml"):] if "<?xml" in raw else raw).iter("node"))
    except Exception:
        return []


def find(label):
    """Centre of the matching node; for navigation tabs the bottom-most match wins."""
    hits = []
    for n in nodes():
        if label in (n.get("text"), n.get("content-desc")):
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds", ""))
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                hits.append(((x1 + x2) // 2, (y1 + y2) // 2))
    if not hits:
        return None
    return max(hits, key=lambda p: p[1]) if label in ("Islands", "Player", "Review", "Progress", "More") else hits[0]


def tap(label, scrolls=6):
    for _ in range(scrolls + 1):
        p = find(label)
        if p:
            adb("shell", "input", "tap", str(p[0]), str(p[1]))
            time.sleep(2.5)
            return True
        adb("shell", "input", "swipe", "500", "1500", "500", "700", "300")
        time.sleep(0.8)
    return False


def alive():
    return adb("shell", "pidof", PKG).strip() != ""


def shot(name):
    if shots:
        os.makedirs(shots, exist_ok=True)
        adb("shell", "screencap", "-p", "/sdcard/ri-shot.png")
        subprocess.run([ADB, "-s", serial, "pull", "/sdcard/ri-shot.png", os.path.join(shots, name + ".png")], capture_output=True)


adb("logcat", "-c")
adb("shell", "am", "force-stop", PKG)
adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
time.sleep(5)
results = []
if find("Start learning") or find("Continue without both voices"):
    shot("00-voices")
    tap("Start learning") or tap("Continue without both voices")
results.append(("islands", bool(find("Your islands")) and alive()))
shot("01-islands")
for tab in ["Player", "Review", "Progress"]:
    ok = tap(tab) and alive()
    results.append((tab, ok))
    shot("02-" + tab.lower())
links = ["Course journey", "Vocabulary", "Kanji journey", "Exam centre", "New personal island",
         "Coach (optional AI)", "Lab (optional AI)", "Voices", "Online voices (optional)", "Settings", "Backup & restore"]
MORE_MARKS = ("Tools and settings", "Units, quizzes, retell and checkpoints", "Import from the website, export, reset")


def on_more():
    return any(find(m) for m in MORE_MARKS)


def open_more():
    """Tap the More tab until the More list is really showing (a tap during a transition can be lost)."""
    for _ in range(3):
        tap("More", scrolls=0)
        if on_more():
            return True
    return False


for link in links:
    open_more()
    ok = tap(link)
    time.sleep(2)
    ok = ok and alive()
    results.append((link, ok))
    shot("03-" + re.sub(r"[^a-z]+", "-", link.lower()).strip("-"))
    for _ in range(3):
        if on_more() or not find("More"):
            break
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(1.5)
    if not find("More"):
        # Back left the app (e.g. from a top-level screen): reopen it where it was.
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
        time.sleep(3)
tap("Islands")
tap("N5")
time.sleep(1)
crash = [l for l in adb("logcat", "-d").splitlines() if "FATAL EXCEPTION" in l or ("AndroidRuntime" in l and " E " in l)]
for name, ok in results:
    print(("PASS " if ok else "FAIL ") + name)
print("crash lines:", len(crash))
for l in crash[:10]:
    print(l)
sys.exit(0 if all(ok for _, ok in results) and not crash else 1)
