# Renshuu Islands

Japanese and English listening practice. You hear a Japanese sentence, then its English
meaning, then you get a gap to answer before the Japanese plays again. It keeps playing with the
screen off.

This repository holds two apps and the course they share:

| Folder | What it is |
|---|---|
| `android/` | The native Android app (Kotlin, Jetpack Compose, Media3). |
| `web/` | The version 8 website it was ported from, kept as the reference. |
| `data/` | The course content (JSON). The Android build packages it; nothing writes to it. |

`extract.mjs` regenerates `data/` from `web/` with Node 24. `Renshuu-Islands-Android-Prompt.md`
is the original specification for the Android app, `START-HERE.md` is the original handoff note
and `SHA256SUMS` checks that the handed-over files are unchanged (`sha256sum -c SHA256SUMS`).

## Install on a phone or emulator

Turn on USB debugging on the phone (or start an emulator), then from this folder:

```sh
./install.sh            # one device attached
./install.sh SERIAL     # several attached; serials come from `adb devices`
```

It builds the debug APK, installs it with `adb install -r` and opens the app. Reinstalling keeps
your progress. It needs JDK 21 and the Android SDK: set `ANDROID_HOME`, or put
`sdk.dir=/path/to/android-sdk` in `android/local.properties`.

## Develop in an emulator

```sh
$ANDROID_HOME/emulator/emulator -list-avds          # names of your virtual devices
$ANDROID_HOME/emulator/emulator -avd NAME &          # opens a window, with sound
./install.sh                                         # after each change
```

Android Studio also works: open the `android/` folder.

## Build and test

Run from `android/`:

```sh
./gradlew clean testDebugUnitTest lintDebug assembleDebug   # unit tests, lint, debug APK
./gradlew connectedDebugAndroidTest                         # instrumented tests on a device
```

Setup, SDK packages and release signing are in [`android/docs/BUILD.md`](android/docs/BUILD.md).
Importing a website backup is in [`android/docs/IMPORT.md`](android/docs/IMPORT.md).
Feature parity with the website is tracked in [`android/PARITY.md`](android/PARITY.md), test
results in [`android/docs/TEST-RESULTS.md`](android/docs/TEST-RESULTS.md) and what is still
unverified in [`android/docs/KNOWN-GAPS.md`](android/docs/KNOWN-GAPS.md).

The website builds on its own: in `web/`, run `node build.mjs` and `node --test tests/*.mjs`.
