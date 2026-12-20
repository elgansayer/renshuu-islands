#!/usr/bin/env python3
"""Draft Google Play release notes from the pull requests merged since the last release tag.

Only pull requests that changed the app itself (app, core or course content code) are listed;
store, docs and tooling changes are left out. An existing notes file is kept unless --force,
so hand edits survive. Play allows 500 characters per language.

Usage: changelog.py --out FILE [--since TAG] [--force]
"""
import argparse
import os
import subprocess
import sys

LIMIT = 500
APP_PATHS = ("android/app/src/main/", "android/core/src/main/", "android/contentgen/")
MORE = "• Smaller fixes and improvements."


def git(*args):
    return subprocess.run(["git", *args], capture_output=True, text=True, check=True).stdout


def last_tag():
    try:
        return git("describe", "--tags", "--abbrev=0", "--match", "v[0-9]*").strip()
    except subprocess.CalledProcessError:
        return ""


def user_facing(paths):
    return any(p.startswith(APP_PATHS) for p in paths)


def merged_titles(since):
    """Titles of the pull requests merged on the first-parent line after `since`, oldest first."""
    rng = [f"{since}..HEAD"] if since else ["HEAD"]
    out = git("log", "--merges", "--first-parent", "--reverse", "--format=%H%x1f%b%x1e", *rng)
    titles = []
    for record in filter(None, (r.strip() for r in out.split("\x1e"))):
        sha, _, body = record.partition("\x1f")
        title = body.strip().splitlines()[0].strip() if body.strip() else ""
        if title and user_facing(git("diff", "--name-only", f"{sha}^1", sha).splitlines()):
            titles.append(title)
    return titles


def notes(titles, limit=LIMIT):
    """Bullet list within the limit; when titles do not all fit, a closing line stands for the rest."""
    bullets = list(dict.fromkeys("• " + t.rstrip(".") + "." for t in titles))
    kept = []
    for i, bullet in enumerate(bullets):
        tail = [MORE] if i < len(bullets) - 1 else []
        if len("\n".join(kept + [bullet] + tail)) > limit:
            kept.append(MORE)  # fits: the previous round checked kept + MORE
            break
        kept.append(bullet)
    return "\n".join(kept) or MORE


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--out", required=True)
    ap.add_argument("--since", default=None, help="tag or commit to start after (default: the last v* tag)")
    ap.add_argument("--force", action="store_true", help="replace an existing notes file")
    args = ap.parse_args()

    if os.path.exists(args.out) and not args.force:
        print(f"Keeping {args.out} (use FORCE=1 to redraft):\n")
        print(open(args.out, encoding="utf-8").read().rstrip())
        return 0
    since = last_tag() if args.since is None else args.since
    text = notes(merged_titles(since))
    os.makedirs(os.path.dirname(args.out) or ".", exist_ok=True)
    with open(args.out, "w", encoding="utf-8") as f:
        f.write(text + "\n")
    print(f"Drafted {args.out} from pull requests since {since or 'the first commit'} "
          f"({len(text)}/{LIMIT} characters). Edit it into words for learners before publishing:\n")
    print(text)
    return 0


if __name__ == "__main__":
    sys.exit(main())
