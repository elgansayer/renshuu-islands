# Building Renshuu Islands for Android

The Android app lives in `android/` next to the reference website (`web/`) and the shared course
data (`data/`). The build reads `data/` and never writes to it. Nothing in `web/` is used or
changed. The website keeps building and running on its own.

## Toolchain

| Tool | Version | Notes |
|---|---|---|
| JDK | 21 (OpenJDK 21) | Gradle and the Kotlin toolchain both use JDK 21. Source and target compatibility are Java 17. |
| Gradle | 9.6.0 | Through the wrapper (`./gradlew`). Do not use a system Gradle. |
| Android Gradle Plugin | 9.5.3 | It has Kotlin built in, so there is no separate Kotlin Android plugin. |
| Kotlin | 2.4.21 | KSP 2.3.16 (Room). |
| compileSdk / targetSdk | 37 (Android 17, platform `android-37.2`) | The Compose BOM 2026.12.00 needs platform minor level 2. |
| minSdk | 26 (Android 8.0) | |
| Build tools | 37.0.0 | |

All library versions are in `gradle/libs.versions.toml`. The main ones are Compose BOM
2026.12.00 with Material 3, Media3 1.11.1 (ExoPlayer and MediaSessionService), Room 2.8.5,
DataStore 1.2.1, coroutines 1.10.2 and kotlinx.serialization 1.12.0.

## One-time setup

1. Install JDK 21 and set `JAVA_HOME`. On Debian or Ubuntu that is
   `/usr/lib/jvm/java-21-openjdk-amd64`.
2. Install the Android SDK command-line tools, then the packages below. This machine keeps the
   SDK in `~/.local/opt/android-sdk`, without root.
   ```sh
   sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;37.0.0" "emulator" \
              "system-images;android-37.0;google_apis_playstore;x86_64"
   ```
3. Point the build at the SDK. Either set `ANDROID_HOME`, or create `android/local.properties`
   containing `sdk.dir=/absolute/path/to/android-sdk`. That file is machine-specific.

## Commands

Run every command from `android/`.

```sh
# Full verification. Unit tests (core and app), lint and a debug APK.
./gradlew clean testDebugUnitTest lintDebug assembleDebug

# Pure Kotlin core only (course model, player cases, lesson engine, backup normaliser, ...).
# :core is a plain JVM module; :core:testDebugUnitTest is an alias for :core:test, so the
# full command above runs the core tests too.
./gradlew :core:test

# Instrumented tests on a connected emulator or device. With several devices attached, pick
# one with ANDROID_SERIAL. Uninstall the app first: the test runner does not replace an
# installed copy, and then Gradle reports success although nothing ran. Check tests="14" in
# the result XML.
adb -s emulator-5554 uninstall com.elgansayer.renshuuislands
ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest

# Release APK. It is unsigned unless signing properties are supplied (see below).
./gradlew assembleRelease

# Build the debug APK, install it on the connected phone or emulator over adb and open it.
../install.sh            # or ../install.sh SERIAL with several devices attached
```

During the build, the `:contentgen` module turns `../data` into a read-only SQLite database
that ships as an app asset. It checks the counts first (620 islands, 9,300 lines and so on) and
fails the build if the data does not validate. It writes only under `build/`.

## Output paths

| Output | Path |
|---|---|
| Debug APK | `android/app/build/outputs/apk/debug/app-debug.apk` |
| Release APK (unsigned) | `android/app/build/outputs/apk/release/app-release-unsigned.apk` |
| Core unit test results | `android/core/build/test-results/test/*.xml`, report `android/core/build/reports/tests/test/index.html` |
| App unit test results | `android/app/build/test-results/testDebugUnitTest/*.xml` |
| Lint report | `android/app/build/reports/lint-results-debug.html` (and `.xml`, `.txt`) |
| Instrumented test results | `android/app/build/outputs/androidTest-results/connected/debug/` |
| Bundled content database | `android/app/build/generated/contentAssets/content/content.db` |
| Room schemas (checked in) | `android/app/schemas/` |

## Scripts

| Script | Purpose |
|---|---|
| `tools/device-soak.sh` | Screen-off playback soak (default 60 minutes) with optional `--offline` and `--doze`. Prints PASS/FAIL and saves `dumpsys` output and screenshots. See `docs/DEVICE-CHECKLIST.md`. |
| `tools/ui-walk.py SERIAL [--shots DIR]` | Opens every main screen through the real UI with uiautomator and reports crashes. Used for the release smoke test. |
| `tools/media-keys.sh` | Headset-style media keys (play, pause in the answer gap with a 30 s wait, next, previous) with the display off. |
| `tools/web-roundtrip/run.sh SERIAL [OUT]` | Website backup made by the real site from synthetic activity, imported on the device through the file picker. Also checks the preview, resume, next-day continue (clock moved with `adb root` or, without root, a `cmd time_detector` time suggestion), the Anki CSV against the website's, and the app's export restored by the website. Needs Node, Google Chrome and network once for `playwright-core`. |
| `tools/parity-check.py` | Confirms every `pass` result in `PARITY.md` against the JUnit XML of the last unit and instrumented runs. |
| `../install.sh [SERIAL]` | Builds the debug APK, installs it over adb (`adb install -r`, which keeps the app's data) and opens the app. |

Recorded results, including exact commands and counts, are in `docs/TEST-RESULTS.md`. Raw logs
and screenshots are in `android/evidence/`.

## Release identity

The application id, version code and version name are Gradle properties:

```sh
./gradlew assembleRelease -PriApplicationId=com.example.other -PriVersionCode=7 -PriVersionName=1.2.0
```

The defaults are `com.elgansayer.renshuuislands`, 1 and 1.0.0.

The release build is signed only when the signing properties come from outside source control,
for example from `~/.gradle/gradle.properties` or `-P` flags:

```properties
riStoreFile=/path/to/release.jks
riStorePassword=...
riKeyAlias=...
riKeyPassword=...
```

No keystore, password or signing configuration is stored in this repository. No production
release has been signed.

## Installing on a device

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The app needs no account and no network. Offline playback needs one Japanese (ja-JP) and one
English (en-GB is preferred) text-to-speech voice. The first screen checks for both voices and
links to the system voice installer.
