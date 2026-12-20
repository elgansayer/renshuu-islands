#!/usr/bin/env python3
"""Checks every `pass` result in PARITY.md against the JUnit XML of the last test runs.

    python3 tools/parity-check.py        (run from android/ after the unit and instrumented tests)

A row passes this check when every test class it names has XML results with no failure, error
or skip, and every backticked test name after a class (full name, or the first words of a
Kotlin backtick name) is in that class's passed set. Rows that name a class but no single test
are reported as whole-suite passes. Text after "None found" in a cell is ignored, because it
lists web names that have no native test. A row that names a device script (web-roundtrip,
media-keys, device-soak) is confirmed only if every saved evidence log of that script finished
with no FAIL line. Exits 1 if any `pass` row cannot be confirmed.
"""
import collections
import glob
import re
import sys
import xml.etree.ElementTree as ET

XML = (glob.glob("core/build/test-results/test/*.xml")
       + glob.glob("app/build/test-results/testDebugUnitTest/*.xml")
       + glob.glob("evidence/connected-emulator-*/*.xml"))

passed, failed = collections.defaultdict(set), set()
for path in XML:
    for case in ET.parse(path).getroot().iter("testcase"):
        cls = case.get("classname").split(".")[-1]
        if any(case.find(tag) is not None for tag in ("failure", "error", "skipped")):
            failed.add(cls)
        else:
            passed[cls].add(case.get("name"))


# Device scripts: a row naming one is confirmed only by that script's saved evidence.
SCRIPTS = {
    "tools/web-roundtrip/run.sh": ("evidence/web-roundtrip-*/android-roundtrip.txt", "done: 0 failure(s)"),
    "tools/media-keys.sh": ("evidence/media-keys-*.txt", "done: 0 failure(s)"),
    "tools/device-soak.sh": ("evidence/soak-final-*/soak.log", "PASS foreground service running at the end"),
}


def script_ok(cell):
    for script, (pattern, needle) in SCRIPTS.items():
        if script in cell:
            logs = glob.glob(pattern)
            if not logs:
                return False, f"no evidence for {script}"
            bad = [l for l in logs if needle not in open(l, encoding="utf-8").read()
                   or re.search(r"(^|\] )FAIL ", open(l, encoding="utf-8").read(), re.M)]
            if bad:
                return False, f"{script} evidence has failures: {bad}"
    return True, None


def verdict(cell):
    cell = cell.split("None found")[0]
    ok, why = script_ok(cell)
    if not ok:
        return None, why
    refs = list(re.finditer(r"(\w+Test)\.kt", cell))
    if not refs:
        if any(s in cell for s in SCRIPTS):
            return "device script evidence passed", None
        return None, "no test file named"
    named = 0
    for i, ref in enumerate(refs):
        cls = ref.group(1)
        end = refs[i + 1].start() if i + 1 < len(refs) else len(cell)
        if cls not in passed or cls in failed:
            return None, f"no passing results for {cls}"
        for name in re.findall(r"`([^`]+)`", cell[ref.end():end]):
            if "/" in name:  # a script path, confirmed by script_ok above
                continue
            short = re.sub(r"\s*\([^)]*\)\s*$", "", name).strip()
            if name in passed[cls] or short in passed[cls] or any(t.startswith(name + " ") for t in passed[cls]):
                named += 1
            else:
                return None, f"{cls}.{name} not found among passed tests"
    return ("named tests passed" if named else "whole suite passed"), None


if not XML:
    sys.exit("No JUnit XML found. Run the tests first.")
counts, problems = collections.Counter(), []
for line in open("PARITY.md", encoding="utf-8"):
    if not line.startswith("| "):
        continue
    cells = [c.strip() for c in line.strip().strip("|").split("|")]
    if not re.search(r"\bpass\b", cells[-1]):
        continue
    ok, why = verdict(cells[4] if len(cells) >= 6 else cells[0])
    if ok:
        counts[ok] += 1
    else:
        problems.append(f"{cells[0][:70]}: {why}")
print(f"XML files: {len(XML)}; pass rows confirmed: {sum(counts.values())} ({dict(counts)})")
for p in problems:
    print("UNCONFIRMED", p)
sys.exit(1 if problems else 0)
