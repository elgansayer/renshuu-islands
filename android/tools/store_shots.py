#!/usr/bin/env python3
"""Take the Google Play phone screenshots from an installed build, over adb.

The phone is switched to the theme, a 1080 x 2160 screen and a clean demo status bar for the
shots, with the screen kept on, and put back exactly as it was afterwards, even when a step
fails. The old screenshots are replaced only once every new one was taken. A locked phone is
refused: unlock it first.

Usage: store_shots.py --out DIR [--serial SERIAL] [--adb PATH] [--theme dark|light]
"""
import argparse
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET

PKG = "com.elgansayer.shimasanpo"
SIZE = (1080, 2160)  # Play rejects screenshots longer than twice their width.
TABS = ("Islands", "Study", "Review", "Progress", "Settings")
MINI_PLAYER_LINE = re.compile(r"^Line \d+ of \d+$")


class Phone:
    def __init__(self, adb, serial):
        self.base = [adb] + (["-s", serial] if serial else [])

    def run(self, *args):
        return subprocess.run(self.base + list(args), capture_output=True, text=True, errors="replace",
                              stdin=subprocess.DEVNULL).stdout

    def shell(self, *args):
        return self.run("shell", *args).strip()

    def nodes(self):
        self.shell("uiautomator", "dump", "/sdcard/store-shots.xml")
        raw = self.run("exec-out", "cat", "/sdcard/store-shots.xml")
        try:
            return list(ET.fromstring(raw[raw.index("<?xml"):]).iter("node"))
        except (ValueError, ET.ParseError):
            return []

    def find(self, match, bottom=False):
        """Centre of the first node whose text or description matches; the bottom-most one for tabs."""
        hits = []
        for n in self.nodes():
            labels = (n.get("text") or "", n.get("content-desc") or "")
            if any(match(label) for label in labels):
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds", "")))
                hits.append(((x1 + x2) // 2, (y1 + y2) // 2))
        if not hits:
            return None
        return max(hits, key=lambda p: p[1]) if bottom else hits[0]

    def has(self, label):
        return self.find(lambda t: t == label) is not None

    def tap(self, label, bottom=False, wait=2.0):
        p = self.find(label if callable(label) else (lambda t: t == label), bottom)
        if p:
            self.shell("input", "tap", str(p[0]), str(p[1]))
            time.sleep(wait)
        return p is not None

    def back(self):
        self.shell("input", "keyevent", "KEYCODE_BACK")
        time.sleep(1.5)

    def wait_for_any(self, labels, timeout=30.0):
        """Wait until one of [labels] shows. A first launch right after boot can take well over 5s."""
        end = time.monotonic() + timeout
        while True:
            if any(n.get("text") in labels or n.get("content-desc") in labels for n in self.nodes()):
                return True
            if time.monotonic() >= end:
                return False
            time.sleep(1)

    def swipe_up(self):
        self.shell("input", "swipe", "540", "1600", "540", "500", "300")
        time.sleep(1)

    def screenshot(self, path):
        with open(path, "wb") as f:
            subprocess.run(self.base + ["exec-out", "screencap", "-p"], stdout=f, stdin=subprocess.DEVNULL, check=True)
        size = png_size(path)
        box = letterbox(size, SIZE)
        if box:
            crop(path, box)
            size = png_size(path)
        if size != SIZE:
            raise RuntimeError(f"{os.path.basename(path)} is {size}, expected {SIZE}")


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(24)
    if head[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    return int.from_bytes(head[16:20], "big"), int.from_bytes(head[20:24], "big")


def letterbox(size, wanted):
    """The crop box of a capture that shows the wanted screen centred between bars, else None.

    Older Android (8.x) keeps the physical size in screencap and draws a `wm size` override centred
    inside it, so a 1080 x 2340 capture holds the 1080 x 2160 screen between 90px bars.
    """
    if not size or size == wanted or size[0] != wanted[0] or size[1] < wanted[1]:
        return None
    top = (size[1] - wanted[1]) // 2
    return 0, top, wanted[0], top + wanted[1]


def crop(path, box):
    try:
        from PIL import Image
    except ImportError:
        raise RuntimeError("this device letterboxes the screenshot size; install Pillow to crop it") from None
    with Image.open(path) as im:
        im.crop(box).save(path)


def demo(phone, *args):
    phone.shell("am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", *args)


def locked(phone):
    """Wake the screen and report whether a secure lock (PIN, pattern, password) still covers it."""
    phone.shell("input", "keyevent", "KEYCODE_WAKEUP")
    phone.shell("wm", "dismiss-keyguard")  # only a swipe lock goes; a secure one stays
    time.sleep(1)
    return "deviceLocked=1" in phone.shell("dumpsys", "trust")


def prepare(phone, theme):
    """Switch the phone to screenshot settings and return a function that undoes it."""
    night = phone.shell("cmd", "uimode", "night").split(":")[-1].strip() or "no"
    size_override = re.search(r"Override size: (\d+x\d+)", phone.shell("wm", "size"))
    demo_allowed = phone.shell("settings", "get", "global", "sysui_demo_allowed")
    stay_on = phone.shell("settings", "get", "global", "stay_on_while_plugged_in")

    def restore():
        demo(phone, "exit")
        phone.shell("settings", "put", "global", "sysui_demo_allowed", demo_allowed if demo_allowed in ("0", "1") else "0")
        phone.shell("wm", "size", size_override.group(1) if size_override else "reset")
        phone.shell("cmd", "uimode", "night", night)
        phone.shell("settings", "put", "global", "stay_on_while_plugged_in", stay_on if stay_on.isdigit() else "0")

    # A short screen timeout would turn the screen off and lock the phone mid-run.
    phone.shell("settings", "put", "global", "stay_on_while_plugged_in", "7")
    phone.shell("cmd", "uimode", "night", "yes" if theme == "dark" else "no")
    phone.shell("wm", "size", f"{SIZE[0]}x{SIZE[1]}")
    phone.shell("settings", "put", "global", "sysui_demo_allowed", "1")
    demo(phone, "enter")
    demo(phone, "clock", "-e", "hhmm", "0930")
    demo(phone, "battery", "-e", "level", "100", "-e", "plugged", "false")
    demo(phone, "network", "-e", "wifi", "show", "-e", "level", "4")
    demo(phone, "network", "-e", "mobile", "hide")
    demo(phone, "notifications", "-e", "visible", "false")
    return restore


def open_tab(phone, tab, mark):
    """Show a bottom tab at its top level, identified by a label only that level shows."""
    for _ in range(4):
        phone.tap(tab, bottom=True)
        if phone.has(mark):
            return
        phone.back()
    raise RuntimeError(f"could not open the {tab} tab")


def open_study(phone, link, mark):
    open_tab(phone, "Study", "Units, quizzes, retell and checkpoints")
    if not phone.tap(link, wait=3):
        raise RuntimeError(f"no '{link}' on the Study tab")
    for _ in range(2):  # a screen can reopen deeper where it was left; step back to its start
        if phone.has(mark):
            return
        phone.back()
    if not phone.has(mark):
        raise RuntimeError(f"'{link}' did not show '{mark}'")


def ensure_mini_player(phone):
    """The Player opens from the mini player, which appears once something has played."""
    if phone.find(MINI_PLAYER_LINE.match, bottom=True):
        return
    for start in ("Resume audio", "Play"):
        if phone.tap(start, wait=4):
            phone.tap("Pause", bottom=True)
            break
    open_tab(phone, "Islands", "Your islands")
    if not phone.find(MINI_PLAYER_LINE.match, bottom=True):
        raise RuntimeError("no mini player: play any island once, then run this again")


def take(phone, workdir):
    phone.shell("am", "force-stop", PKG)
    phone.shell("am", "start", "-W", "-n", f"{PKG}/.MainActivity")
    if not phone.wait_for_any({"Welcome to Shima Sanpo", *TABS}):
        raise RuntimeError("the app did not show its first screen within 30 seconds")
    time.sleep(2)
    if phone.has("Welcome to Shima Sanpo"):  # a fresh install: its button is below the fold
        for _ in range(4):
            if phone.has("Start learning"):
                break
            phone.swipe_up()
        phone.tap("Start learning", wait=3)
    open_tab(phone, "Islands", "Your islands")
    ensure_mini_player(phone)
    shots = []

    def shot(name):
        time.sleep(1.5)
        path = os.path.join(workdir, name + ".png")
        phone.screenshot(path)
        shots.append(path)
        print("took", name)

    shot("1_islands")
    phone.tap(MINI_PLAYER_LINE.match, bottom=True, wait=3)
    if not phone.has("Sleep timer"):
        raise RuntimeError("the mini player did not open the Player")
    shot("2_player")
    phone.back()
    open_study(phone, "Course journey", "Island map · N5 to N2")
    shot("3_course-journey")
    open_study(phone, "Vocabulary", "Find a word")
    shot("4_vocabulary")
    open_study(phone, "Kanji journey", "Find a character")
    shot("5_kanji-journey")
    open_tab(phone, "Islands", "Your islands")
    return shots


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--out", required=True, help="phoneScreenshots directory to replace")
    ap.add_argument("--serial", default=os.environ.get("ANDROID_SERIAL") or None)
    ap.add_argument("--adb", default=os.environ.get("ADB", "adb"))
    ap.add_argument("--theme", choices=("dark", "light"), default="dark")
    args = ap.parse_args()

    phone = Phone(args.adb, args.serial)
    if not phone.shell("pm", "path", PKG):
        sys.exit(f"{PKG} is not installed on the phone; run 'make install' first.")
    if locked(phone):
        sys.exit("The phone is locked. Unlock it, then run this again.")
    restore = prepare(phone, args.theme)
    with tempfile.TemporaryDirectory() as workdir:
        try:
            shots = take(phone, workdir)
        except (RuntimeError, subprocess.CalledProcessError) as e:
            shown = [n.get("text") or n.get("content-desc") for n in phone.nodes()]
            print(f"Screenshots failed, the old ones are kept: {e}", file=sys.stderr)
            print("On screen: " + " | ".join(t for t in shown if t)[:400], file=sys.stderr)
            return 1
        finally:
            restore()
        os.makedirs(args.out, exist_ok=True)
        for old in os.listdir(args.out):
            if old.endswith(".png"):
                os.remove(os.path.join(args.out, old))
        for path in shots:
            shutil.copy(path, args.out)
    print(f"{len(shots)} screenshots in {args.out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
