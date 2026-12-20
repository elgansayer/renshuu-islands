#!/usr/bin/env python3
"""Uploads Shima Sanpo to Google Play with the Play Developer API (v3 edits).

    play_publish.py bundle  --key KEY.json --aab FILE.aab --track internal [--notes FILE] [--status completed]
    play_publish.py listing --key KEY.json [--metadata DIR] [--images]

`bundle` uploads an app bundle and puts it on a track with its release notes. `listing` uploads
the store listing text (and with --images the icon, feature graphic and phone screenshots) from
the fastlane-style folder fastlane/metadata/android/<language>/. Each command is one edit that
is committed only if every step succeeds.

The key is a Google Cloud service account JSON key with access to the app in Play Console
(Setup > API access). Google requires the very first bundle of a new app to be uploaded by hand
in Play Console; after that this script can publish. A draft app (never published) only accepts
`--status draft`.

Run with: uv run --with google-auth --with requests python play_publish.py ...
"""
import argparse
import json
import pathlib
import sys

PACKAGE = "com.elgansayer.shimasanpo"
API = "https://androidpublisher.googleapis.com"
SCOPE = "https://www.googleapis.com/auth/androidpublisher"
IMAGE_TYPES = {"icon": "icon.png", "featureGraphic": "featureGraphic.png"}
LIMITS = {"title": 30, "short_description": 80, "full_description": 4000}


class PlayError(Exception):
    pass


class Edit:
    """One Play Developer API edit for PACKAGE."""

    def __init__(self, session, api=API, package=PACKAGE):
        self.s, self.api, self.package = session, api.rstrip("/"), package
        self.id = self._json("POST", f"/androidpublisher/v3/applications/{package}/edits", json={})["id"]

    def _url(self, path, upload=False):
        base = f"{self.api}/upload" if upload else self.api
        return f"{base}/androidpublisher/v3/applications/{self.package}/edits/{self.id}{path}"

    def _json(self, method, url, **kw):
        if url.startswith("/"):
            url = self.api + url
        r = self.s.request(method, url, timeout=600, **kw)
        if r.status_code >= 300:
            raise PlayError(f"{method} {url.split('?')[0]} failed with HTTP {r.status_code}: {r.text[:500]}")
        return r.json() if r.content else {}

    def upload_bundle(self, aab: pathlib.Path) -> int:
        with aab.open("rb") as f:
            out = self._json("POST", self._url("/bundles", upload=True) + "?uploadType=media",
                             data=f, headers={"Content-Type": "application/octet-stream"})
        return int(out["versionCode"])

    def set_track(self, track, version_code, status, notes, language, fraction=None):
        release = {"versionCodes": [str(version_code)], "status": status}
        if fraction is not None:
            release["userFraction"] = fraction
        if notes:
            release["releaseNotes"] = [{"language": language, "text": notes}]
        self._json("PUT", self._url(f"/tracks/{track}"), json={"track": track, "releases": [release]})

    def set_listing(self, language, title, short, full):
        self._json("PUT", self._url(f"/listings/{language}"), json={
            "language": language, "title": title, "shortDescription": short, "fullDescription": full})

    def replace_images(self, language, image_type, files):
        self._json("DELETE", self._url(f"/listings/{language}/{image_type}"))
        for f in files:
            self._json("POST", self._url(f"/listings/{language}/{image_type}", upload=True) + "?uploadType=media",
                       data=f.read_bytes(), headers={"Content-Type": "image/png"})

    def commit(self):
        self._json("POST", self._url(":commit"))


def read_listing(lang_dir: pathlib.Path) -> dict:
    out = {}
    for name, limit in LIMITS.items():
        p = lang_dir / f"{name}.txt"
        if not p.is_file():
            raise PlayError(f"missing {p}")
        text = p.read_text(encoding="utf-8").strip()
        if not text or len(text) > limit:
            raise PlayError(f"{p} has {len(text)} characters; Play allows 1 to {limit}")
        out[name] = text
    return out


def listing_images(lang_dir: pathlib.Path) -> dict:
    images = lang_dir / "images"
    found = {t: [images / f] for t, f in IMAGE_TYPES.items() if (images / f).is_file()}
    shots = sorted((images / "phoneScreenshots").glob("*.png"))
    if shots:
        found["phoneScreenshots"] = shots
    if len(shots) < 2:
        raise PlayError(f"{images / 'phoneScreenshots'} needs at least 2 PNG screenshots, found {len(shots)}")
    return found


def session_for(key: pathlib.Path):
    from google.oauth2 import service_account
    from google.auth.transport.requests import AuthorizedSession
    if not key.is_file():
        raise PlayError(f"no service account key at {key} (see android/docs/PLAY-STORE.md, Publishing)")
    creds = service_account.Credentials.from_service_account_info(json.loads(key.read_text()), scopes=[SCOPE])
    return AuthorizedSession(creds)


def main(argv=None, session=None):
    p = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    p.add_argument("command", choices=["bundle", "listing"])
    p.add_argument("--key", type=pathlib.Path, required=True, help="service account JSON key")
    p.add_argument("--api", default=API, help=argparse.SUPPRESS)
    p.add_argument("--aab", type=pathlib.Path)
    p.add_argument("--track", default="internal", help="internal, alpha (closed), beta (open) or production")
    p.add_argument("--status", default="completed", choices=["completed", "draft", "inProgress", "halted"])
    p.add_argument("--fraction", type=float, help="staged rollout share (0-1) with --status inProgress")
    p.add_argument("--notes", type=pathlib.Path, help="release notes file")
    p.add_argument("--language", default="en-GB")
    p.add_argument("--metadata", type=pathlib.Path,
                   default=pathlib.Path(__file__).resolve().parent.parent / "fastlane/metadata/android")
    p.add_argument("--images", action="store_true", help="also replace the icon, feature graphic and screenshots")
    a = p.parse_args(argv)
    try:
        if a.command == "bundle":
            if not a.aab or not a.aab.is_file():
                raise PlayError(f"no app bundle at {a.aab}")
            if (a.status == "inProgress") != (a.fraction is not None):
                raise PlayError("--fraction goes with --status inProgress, and only with it")
            notes = a.notes.read_text(encoding="utf-8").strip()[:500] if a.notes and a.notes.is_file() else ""
            edit = Edit(session or session_for(a.key), a.api)
            code = edit.upload_bundle(a.aab)
            edit.set_track(a.track, code, a.status, notes, a.language, a.fraction)
            edit.commit()
            print(f"Uploaded version code {code} to the {a.track} track ({a.status}).")
        else:
            lang_dir = a.metadata / a.language
            text = read_listing(lang_dir)
            images = listing_images(lang_dir) if a.images else {}
            edit = Edit(session or session_for(a.key), a.api)
            edit.set_listing(a.language, text["title"], text["short_description"], text["full_description"])
            for image_type, files in images.items():
                edit.replace_images(a.language, image_type, files)
            edit.commit()
            print(f"Updated the {a.language} store listing" + (f" and {sum(map(len, images.values()))} images." if images else "."))
    except PlayError as e:
        print(f"play_publish: {e}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
