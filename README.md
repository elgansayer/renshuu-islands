# Shima Sanpo

Japanese and English listening practice, formerly called Renshuu Islands. Shima Sanpo (島散歩)
means "island walk". You hear a Japanese sentence, then its English
meaning, then you get a gap to answer before the Japanese plays again. It keeps playing with the
screen off.

This repository holds two apps and the course they share:

| Folder | What it is |
|---|---|
| `android/` | The native Android app (Kotlin, Jetpack Compose, Media3). |
| `web/` | The version 8 website it was ported from, kept as the reference. |
| `data/` | The course content (JSON). The Android build packages it; nothing writes to it. |
| `docs/` | The GitHub Pages site: the app's web page and privacy policy. |
| `spec/` | The island pack format shared with KanaPanel and other apps, with its Anki export. |

`extract.mjs` regenerates `data/` from `web/` with Node 24. `Renshuu-Islands-Android-Prompt.md`
is the original specification for the Android app and `START-HERE.md` is the original handoff
note. `SHA256SUMS` lists checksums of the handed-over files and is updated with every intended
change to them, so `sha256sum -c SHA256SUMS` catches accidental edits.

## Island packs and Anki

Islands travel between apps as island packs, a small JSON format described in
[`spec/island-pack`](spec/island-pack/README.md). The app, the website and KanaPanel all read
and write it, and all turn islands into the same Anki import file, so a line saved in any of them
becomes one Anki note. On Android, use the **More** menu on an island (**Export for Anki**,
**Export island pack**) and **Backup & restore → Island packs** to import packs or export all
personal islands. The website has the same buttons under the island list and in Settings.

## Everyday commands

`make` at the repository root lists everything. The common ones:

```sh
make install                    # build the debug APK, install it over adb and open it (keeps progress)
make install SERIAL=R5CT1234    # pick a device when several are attached (`make devices`)
make test                       # unit tests and lint
make logs                       # follow the app's log on the phone
make bundle VERSION=1.0.0       # signed Play bundle in dist/
make publish VERSION=1.0.1      # build and upload to the Play internal track (TRACK=alpha|beta|production)
make listing IMAGES=1           # upload the store listing text, icon, feature graphic and screenshots
make prepare                    # next version: tests, new screenshots, draft release notes, signed bundle
make release TRACK=internal     # upload bundle, notes, listing and screenshots, then tag the version
```

They need JDK 21 and the Android SDK: set `ANDROID_HOME`, or put
`sdk.dir=/path/to/android-sdk` in `android/local.properties`. `./install.sh [SERIAL]` still works
on its own.

## Install on your phone

Over USB: turn on Developer options > USB debugging, plug the phone in, accept the prompt, then
`make install`.

Over Wi-Fi (Android 11 and later): in Developer options > Wireless debugging, choose **Pair
device with pairing code**, then:

```sh
make pair PAIR=192.168.1.20:37011 CODE=123456   # address and code from the pairing dialog
make connect PHONE=192.168.1.20:41234           # address shown on the Wireless debugging screen
make install SERIAL=192.168.1.20:41234
```

## Develop in an emulator

```sh
$ANDROID_HOME/emulator/emulator -list-avds          # names of your virtual devices
$ANDROID_HOME/emulator/emulator -avd NAME &          # opens a window, with sound
make install                                         # after each change
```

Android Studio also works: open the `android/` folder. `make test-device` runs the instrumented
tests; Gradle uninstalls the app and its data afterwards, so back up first on a device you use.

Setup, SDK packages and release signing are in [`android/docs/BUILD.md`](android/docs/BUILD.md).
The Google Play release plan is in [`android/docs/PLAY-STORE.md`](android/docs/PLAY-STORE.md).
The app's web page and privacy policy are published from `docs/` at
<https://elgansayer.github.io/shima-sanpo/>.
Importing a website backup is in [`android/docs/IMPORT.md`](android/docs/IMPORT.md).
Feature parity with the website is tracked in [`android/PARITY.md`](android/PARITY.md), test
results in [`android/docs/TEST-RESULTS.md`](android/docs/TEST-RESULTS.md) and what is still
unverified in [`android/docs/KNOWN-GAPS.md`](android/docs/KNOWN-GAPS.md).

## Compare voices

`tools/voice-lab/` renders the same course lines with several voices into one listening page:
free engines on this PC (VOICEVOX and AivisSpeech in Docker, Kokoro for English) and cloud voices
(Gemini, Azure, OpenAI, ElevenLabs) for whichever keys are in `~/.config/renshuu-islands/keys.env`.
Keys stay in that file and are never committed; neither is the generated audio.

```sh
docker run -d --rm --name ri-voicevox -p 127.0.0.1:50021:50021 voicevox/voicevox_engine:cpu-latest
docker run -d --rm --name ri-aivis -p 127.0.0.1:10101:10101 ghcr.io/aivis-project/aivisspeech-engine:cpu-latest
python3 tools/voice-lab/lab.py                 # or name engines: voicevox aivis gemini azure openai eleven
uv run --python 3.12 --with kokoro-onnx --with soundfile python tools/voice-lab/kokoro_en.py
```

The page is `tools/voice-lab/out/index.html` (set `VOICE_LAB_OUT` to write elsewhere). Kokoro
needs `kokoro-v1.0.onnx` and `voices-v1.0.bin` from the kokoro-onnx releases in
`~/.local/opt/kokoro-onnx/`.

The website builds on its own: in `web/`, run `node build.mjs` and `node --test tests/*.mjs`.
