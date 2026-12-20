# Test results

Recorded on 20 December 2026 on a Linux workstation with JDK 21, Gradle 9.6.0 (wrapper) and the
Android SDK in `~/.local/opt/android-sdk`. Every command below was run from `android/`. Raw logs
and reports are in `android/evidence/`.

No physical device was available. Every on-device result here comes from two emulators:

| Name | Image | Android | Offline voices installed |
|---|---|---|---|
| `emulator-5554` (AVD `ri_api37`) | Google Play, x86_64 | 17 (API 37) | ja-JP, en-US (no en-GB pack) |
| `emulator-5556` (AVD `ri_api26`) | Google APIs, x86_64 | 8.0 (API 26, the minSdk) | ja-JP, en-GB |

## 1. Build gate: unit tests, lint, debug APK

```sh
./gradlew clean testDebugUnitTest lintDebug assembleDebug --no-build-cache
```

Final run (after every code change, including the Gemini client seam used by `AiFlowTest`): `BUILD SUCCESSFUL in 34s`, 70 actionable tasks, all executed. Log: `evidence/gradle-check.log`.

| Part | Result |
|---|---|
| Pure Kotlin core (`:core:testDebugUnitTest`, an alias for `:core:test`) | 28 suites, **254 tests, 0 failures, 0 errors, 0 skipped** |
| App unit tests (`:app:testDebugUnitTest`, Robolectric) | 1 suite (`PlayerContractTest`), **4 tests, 0 failures** |
| Lint (`:app:lintDebug`) | **No issues found** (no errors, no warnings) |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` |

Core suites and their test counts:

| Area | Suites (tests) |
|---|---|
| Playback and player | `LessonEngineTest` (18), `PlayerCasesTest` (5; the first test checks all nine golden sequences from `data/player-cases.json`), `WalkSettingsTest` (4), `SessionRulesTest` (7) |
| Backup and progress | `BackupTest` (11), `ProgressTest` (9) |
| Lessons and course | `LessonRulesTest` (16), `PatternsTest` (7), `JourneyTest` (16), `IslandBuilderTest` (6) |
| Words, kanji, exams | `VocabularyTest` (9), `WordsRoundTripTest` (3), `ScheduleEdgesTest` (4), `KanjiTest` (10), `KanjiWritingTest` (3), `ExamCentreTest` (15) |
| Online voices (mock server only) | `GeminiTtsTest` (8), `CloudProvidersTest` (12), `LocalVoiceServerTest` (9), `ProviderErrorsTest` (18), `ProviderRoutingTest` (4), `ProviderAudioOverflowTest` (1) |
| Optional AI (mock server only) | `GeminiTextTest` (22), `AiConsentTest` (5), `AiResultsTest` (8), `AiIslandsTest` (12), `SpeechRulesTest` (10) |
| Audio | `WavTest` (2) |

The engine tests run on a fake clock with fake voices, so timings such as the 2 s and 5 s gaps,
the 30 s pause (`pauseInAnswerGapResumesTheRemainderOfTheSameExercise`) and the end-of-island
sleep timer are checked exactly, without real waiting.

Report paths:

- Core: `core/build/test-results/test/*.xml` and `core/build/reports/tests/test/index.html`
- App: `app/build/test-results/testDebugUnitTest/*.xml`
- Lint: `app/build/reports/lint-results-debug.html` (also `.xml` and `.txt`)

## 2. Instrumented tests on both emulators

```sh
adb -s emulator-5554 uninstall com.elgansayer.renshuuislands
adb -s emulator-5556 uninstall com.elgansayer.renshuuislands
./gradlew :app:connectedDebugAndroidTest     # runs on every connected device
```

| Test | What it proves | API 37 | API 26 |
|---|---|---|---|
| `PlaybackJourneyTest.guidedBilingualAcrossIslandsWithScreenOffPauseAndResume` | Journeys 2 to 4 against the real `PlaybackService`, real course data and the emulator's offline voices. It checks Guided timing (JA, 2 s, EN, 5 s answer gap, JA). It pauses in the answer gap, waits 30 s and resumes the rest of the gap. It crosses an island boundary with the display off, skips a line and goes back, then stops, reconnects and gets the same island and line. | pass, 61.1 s | pass, 63.0 s |
| `AppUiTest.onboardingThenIslandsThenIsland` | Journey 1 on a clean install: the voice check, Start learning, the islands map and an island's lines. | pass, 2.4 s | pass, 1.6 s |
| `AppUiTest.everyMoreDestinationOpensAndReturns` | Every More destination opens and Back returns to More: Course journey, Vocabulary, Kanji journey, Exam centre, New personal island, Coach, Lab, Voices, Online voices, Settings, Backup & restore. Progress shows Exam history. | pass, 12.4 s | pass, 10.8 s |
| `AppUiTest.reselectingIslandsTabReturnsToTheMap` | Tapping the Islands tab while an island page is open returns to the map. It fails with the fix reverted. | pass, 1.9 s | pass, 1.2 s |
| `ProductFlowTest.builderCreatesAPersonalIslandFromTheScreen` | The personal-island builder screen: name and two sentences typed in, Create island. The island opens, and both sentences are saved with it. | pass, 2.5 s | pass, 1.8 s |
| `ProductFlowTest.quickDiagnosticRunsToResultsAndIsSavedInHistory` | Exam centre > Quick diagnostic stepped through to submission. The results screen shows the score, and the run is saved in the exam history. | pass, 5.1 s | pass, 4.0 s |
| `BackupImportTest.previewCommitAndReimportAreIdempotent` | Journey 5 with a synthetic website backup. The preview counts match, custom islands and results are kept, the bookmark is restored, and importing the same file again changes nothing. | pass, 0.8 s | pass, 0.7 s |
| `BackupImportTest.resetKeepsASafetyBackupThenClearsLearnerDataKeysAndRecordings` | Reset writes a listed safety backup first. That backup holds the custom island but no key. Reset then clears the learner data, the saved keys and the cached voice recordings. | pass, 0.6 s | pass, 0.5 s |
| `BackupImportTest.damagedBackupLeavesDataUnchanged` | A damaged file is rejected and the learner data is untouched. | pass, 0.3 s | pass, 0.2 s |
| `MigrationTest.v1ToV2KeepsLearnerData` | Room schema v1 learner data survives the upgrade to v2. | pass, <0.1 s | pass, <0.1 s |
| `MigrationTest.interruptedUpgradeRollsBackAndCanBeRetried` | A failed upgrade rolls back and can be retried. | pass, <0.1 s | pass, 0.1 s |
| `RegexCompatTest.scriptClassesCompileAndMatchOnThisDevice` | Japanese script regexes compile and match on the device's ICU engine. | pass, <0.1 s | pass, <0.1 s |
| `AiFlowTest.labTopicBecomesASavedIsland` | The optional Gemini helper through the real Lab screen, against a loopback mock Gemini server on the device (no network, no real key). Consent and a saved key are set, a topic is typed and Generate my island is pressed. The request goes to `/v1beta/interactions` with the key only in the `x-goog-api-key` header and `store: false`, and the reply is saved as a custom island with both sentences. | pass, 4.7 s | pass, 4.5 s |
| `AiFlowTest.coachFeedbackCanBeAddedToTheIsland` | The Coach screen against the same mock: kana typed in, Get kana feedback, the correction is shown, and Add to my island saves it as a sentence. With the screens pointed back at the default client (network off), both AI tests fail as they should. | pass, 2.6 s | pass, 2.1 s |

Totals: **API 37: 14 tests, 0 failures. API 26: 14 tests, 0 failures.**

Raw results:

- `evidence/connected-emulator-5554/TEST-ri_api37(AVD) - 17.xml`
- `evidence/connected-emulator-5556/TEST-ri_api26(AVD) - 8.0.0.xml`
- Gradle log for the run on both: `evidence/connected-emulators.log` (`BUILD SUCCESSFUL in 1m 41s`)

On a run's last pass, the build output is copied to
`app/build/outputs/androidTest-results/connected/debug/`.

**Check the XML, not only the Gradle exit code.** This AGP test runner installs without
replacing. If the app is already installed (for example by `adb install` or the scripts below),
the install fails with `INSTALL_FAILED_ALREADY_EXISTS` and no test runs. Gradle still prints
`BUILD SUCCESSFUL` and writes a result file with `tests="0"`. This happened twice during this
work. Uninstall the app first (`adb uninstall com.elgansayer.renshuuislands`), and always
confirm the test count (`tests="14"`) in the XML.

## 3. Sixty-minute screen-off soak

Script: `tools/device-soak.sh` (usage is in its header and in `DEVICE-CHECKLIST.md`). It drives
the real app through adb and does the following:

1. Installs the APK on a clean device and turns Wi-Fi and mobile data off.
2. Finishes onboarding, opens the player and taps Play.
3. Turns the display off with `KEYCODE_SLEEP` and forces Doze deep idle.
4. Every 5 minutes, records the media session, the foreground service and the power state.
5. At the end, wakes the device, saves `dumpsys` output and screenshots, and pauses playback.

No screen-wake trick is used. The app has no `FLAG_KEEP_SCREEN_ON`, no screen wake lock and
no turn-screen-on flag. While audio plays, Media3 holds only a partial CPU wake lock
(`setWakeMode(C.WAKE_MODE_LOCAL)`), which is the standard for background audio. The display
stays asleep for the whole hour.

### Final build

```sh
ADB=~/.local/opt/android-sdk/platform-tools/adb tools/device-soak.sh -s emulator-5554 -m 60 \
  --apk app/build/outputs/apk/debug/app-debug.apk --offline --doze --out evidence/soak-final-api37
```

The soak ran from 06:47:03 to 07:47:35 UTC on 20 December 2026, on the final debug APK, after
the app was uninstalled so the run started from a fresh install, with no network and Doze forced.
The output is in `evidence/soak-final-api37/` (`soak.log`, `dumpsys-media_session.txt`,
`dumpsys-audio.txt`, `dumpsys-power.txt`, `dumpsys-activity-services.txt`, `ui.xml`, `start.png`,
`end.png` and `learner-summary.txt`).

- **PASS: playing at every sample.** All 13 samples show `state=PLAYING(3)` and
  `mWakefulness=Asleep`. Doze was in deep idle (`IDLE`) at 12 samples; the last one, at
  07:47:32, fell in a Doze maintenance window (`IDLE_MAINTENANCE`).
- **PASS: metadata advanced during the run.** The sentence changed between samples, for example
  "It’s that blue book over there." at 07:12.
- **PASS: foreground service running at the end.**
- Wake locks attributed to the app's uid were all partial; `dumpsys-power.txt` has no screen or
  full wake lock at all. The app's own was `ExoPlayer:WakeLockManager`. The system also held its
  usual `AudioMix` lock for audio output and short `NotificationManagerService:post` locks for
  the media notification, both attributed to the app.
- Learner database afterwards, read with `run-as`: inside the soak window, **226 lines credited
  as heard** across **16 islands**. That is 451 heard rows, spanning 60.2 minutes. The media-key
  check that followed added 3 rows; the bookmark after it was `n5-plus-day-3`, Guided, gap
  2000 ms, answer 5000 ms.
- Credit is given only for completed Japanese speech. The engine tests cover this, and also
  that listening never marks a line as known.
- These numbers are identical to the earlier runs. With the same voices and settings, the
  timeline is deterministic.

### Headset-style media keys with the display off

```sh
ADB=~/.local/opt/android-sdk/platform-tools/adb tools/media-keys.sh -s emulator-5554 \
  --out evidence/media-keys-api37.txt
```

This ran straight after the soak, on the same final build (07:47:35 to 07:48:39 UTC). The keys go through `cmd media_session dispatch`, which is
the system's media button routing: the same path a wired or Bluetooth headset button takes. It
differs from the instrumented test, which uses a `MediaController`. **7/7 PASS:**

- Play starts with the display off.
- Pause during the answer gap (after "On Monday there is an exam.", "Say it in Japanese") stops playback.
- 30 s later it is still paused on the same sentence. There is no auto-resume.
- Play resumes the same sentence.
- Next moves on to 試験はいつですか。, and previous within 3 s goes back one sentence (月曜日に試験があります。).
- Previous after 4 s restarts the current sentence. This is the usual media-player behaviour
  (`LessonEngine.previousOrRestart`).

On the first attempt, previous was pressed 4 s after next. It restarted the sentence, which is
the intended behaviour, so the script was wrong and now tests both cases.

The same script on the **API 26 emulator** also passed **7/7** on the final debug APK
(`evidence/media-keys-api26.txt`). A one-minute `device-soak.sh` run installed the APK and
started a fresh Guided lesson first. Android 8 has no `cmd media_session`, so the script uses the
older `media dispatch` there. The pause landed in the answer gap after "I’m a teacher too.",
"Say it in Japanese", and 30 s later it was still paused on that sentence.

`input keyevent` was not used, for this reason. On an Android 8 emulator with no lock screen,
an injected media key goes to the app window while the display is off. The window drops the
key-down, so the session only gets the key-up. A hardware headset button takes the system's
media key path instead; see `DEVICE-CHECKLIST.md`.

### Earlier build

An earlier run used the same command with the output in `evidence/soak-emulator-api37/`. That
build was older than the session-security and navigation fixes. It also passed all three
checks, with 13 samples. It credited 226 lines across 16 islands, and 451 heard rows spanned
60.2 minutes. The device was `Asleep` and playing at every sample, and in deep idle at 12 of 13; one sample
fell in a Doze maintenance window.

## 4. Website backup round trip, Anki CSV and next-day continue

The Anki CSV export described here was later replaced by the Anki text file and island packs, and
`evidence/web-roundtrip-api26/` now holds the run from that change: see section 9b. The API 37
directory and the table below are from the final run.

```sh
ADB=~/.local/opt/android-sdk/platform-tools/adb tools/web-roundtrip/run.sh emulator-5556 evidence/web-roundtrip-api26
ADB=~/.local/opt/android-sdk/platform-tools/adb tools/web-roundtrip/run.sh emulator-5554 evidence/web-roundtrip-api37
```

This covers acceptance journey 5 with a real website backup. It also covers "stop, reopen
tomorrow, continue" from journey 4. No learner's own backup is used.

**1. Make a real website backup.** `website_export.js` opens the shipped website
(`web/dist/index.html`) in headless Google Chrome with a fresh profile and uses only the site's
own controls to add synthetic activity:

- a personal island made with the builder;
- N4 "Take the right train" line 6 saved as a favourite and recalled;
- two Meaning practice answers, which the site records as results;
- playback started from line 6, which is the bookmark.

It then exports with the site's own Export backup action, and exports the personal island's
Anki CSV from My islands.

**2. Import it on the device through the real UI.** `android_roundtrip.py` does this through the
real UI:

- clears the app's data;
- picks the file in the system file picker (Storage Access Framework, Downloads);
- checks the preview against the file, then imports;
- checks the Islands screen and that the source file is byte-identical afterwards;
- exports the personal island's Anki CSV through the system save dialog;
- taps Resume audio and checks the media session;
- pauses and force-stops the app;
- moves the device clock forward 24 hours, reopens the app, checks the
  Continue card, and continues;
- restores the clock and saves a Website backup through the save dialog.

**3. Import the app's export back into the website.** `website_import.js` imports that export
into a fresh copy of the website with the site's own Import action. It then compares the
restored state, field by field, with the website's original export.

Both runs used the final debug APK, in parallel, on 20 December 2026 between 08:00 and 08:04 UTC. Logs:
`evidence/web-roundtrip-api26.log` and `evidence/web-roundtrip-api37.log`; device results and
the files exchanged are in the matching directories.

| Check | API 26 | API 37 |
|---|---|---|
| Device checks (`android-roundtrip.txt`) | **25/25 PASS** | **25/25 PASS** |
| Preview: personal islands 1, sentences 3, progress records 2, favourites 1, bookmark sentence | pass | pass |
| Safety backup `pre-import-…` made first; source file SHA-256 unchanged after import and export | pass | pass |
| Islands shows "Continue where you stopped · Take the right train · N4 · Line 6"; My islands lists "Synthetic commute" | pass | pass |
| Resume audio plays はい、でも、この電車に乗ったほうがいいですよ。 (line 6) | pass | pass |
| Anki CSV from the app is **byte-identical** to the website's CSV of the same island (497 bytes) | pass | pass |
| Force-stop, clock +24 h, reopen: Continue card on line 6, not N5; Resume plays the same sentence | **pass (next day**, clock set with `adb root`) | **pass (next day**, telephony time suggested with `cmd time_detector`, no root) |
| Clock restored to the real time afterwards (within 2 minutes) | pass | pass |
| Website restores the app's export: personal islands, sentences, favourites, bookmark, speaking scores and each result match its own original export | **7/7 PASS** | **7/7 PASS** |

Earlier manual runs of the same steps used `run-as` to read the learner database after the
import. They confirmed that the website's speaking score, comprehension, results and activity
were all stored. Practice answers in the website session are random, so the result ids differ
between runs.

The clock step on the Google Play image first ran during this work as a same-day reopen,
because that image has no `adb root`. The script now falls back to
`cmd time_detector suggest_telephony_time`, which the shell user may call and automatic time
detection accepts. Writing that fallback briefly broke the script's own source-file check (a
reused variable name), which made one run report a false FAIL; the file on the device was
unchanged, and the runs above are on the corrected script. Only the header comment of `run.sh`
was edited after these runs.

What this found and fixed:

- **Anki CSV.** The app's file lacked the UTF-8 byte order mark that the website puts before
  every export. Every row was already identical, and the app now writes the BOM too.
- **Tab navigation.** Tapping the Islands tab while an island page was open restored that same
  island page instead of returning to the map. Tapping the tab that is already open now returns
  to its first screen. `AppUiTest.reselectingIslandsTabReturnsToTheMap` covers this. With the
  fix reverted, the test fails, as it should.

## 5. Release build

```sh
./gradlew :app:assembleRelease
```

The release build was run after the last source change (the Gemini client seam that
`AiFlowTest` uses). It gave `BUILD SUCCESSFUL in 37s` and produced `app/build/outputs/apk/release/app-release-unsigned.apk`:

- Size: 5,827,064 bytes
- SHA-256: `7f6aa85720065e8e5f43de233f842dee482e1d7804179ae97d3a4b8b83d18894`

Log: `evidence/release-build.log`.

It is minified with R8 and is unsigned. No production key was used or created.

For a smoke test only, a copy was aligned and signed with the standard Android debug key in
`/tmp/ri-release-smoke/`, then installed on the API 26 emulator. That copy is not a deliverable
and was uninstalled afterwards.

- Cold start: `TotalTime: 269` ms (`evidence/release-walk-api26-final/cold-start.txt`).
- `tools/ui-walk.py emulator-5556 --shots evidence/release-walk-api26-final` ran after
  `pm clear`, so onboarding started from scratch. It gave **15/15 PASS with 0 crash lines**:
  Islands, Player, Review, Progress and the 11 More destinations, including Backup & restore.
  The voice check is not one of the 15 checks; it is the walk's first screenshot. Output, `walk.txt` and screenshots: `evidence/release-walk-api26-final/`.
- Its first screenshot shows the API 26 voice check with ja-JP and en-GB both "Offline voice
  ready" and the bilingual sample card.

An earlier walk reported `FAIL Backup & restore`. The app was fine: the walker pressed Back once
too often, because the More header was scrolled out of view. The walker now recognises the More
list by any of three markers and confirms the More tap before it continues.

## 6. Accessibility checks (API 37 emulator)

These were run with the system font scale at 2.0 (200%), in portrait and in landscape:

```sh
adb shell settings put system font_scale 2.0
```

Screenshots are in `evidence/a11y-api37/`. Before the fix:

- Bottom-bar labels wrapped mid-word ("Isla/nds"); see `font200-islands-before-nav-fix.png`.
- In landscape the navigation rail clipped "More", so it could not be reached; see
  `font200-landscape-player-before-nav-fix.png`.

What changed:

- Navigation labels now stay on one line and shrink to fit, down to 8 sp.
- The rail is used only when the window is at least 600 dp wide and 480 dp tall. Otherwise the
  bottom bar is used.
- The rail scrolls if it is still too short.

After the fix (`font200-islands-fixed.png`, `font200-landscape-nav-fixed.png`,
`font200-landscape-player-fixed.png`), all five tabs were reachable in both orientations, with
no crash.

Not checked by a person: TalkBack was not used end to end. Content descriptions and 48 dp touch
targets (24 explicit size rules in the UI code, plus Material 3's minimum interactive size)
were checked by code review only. That the countdown does not spam
TalkBack is covered by code review only. The countdown freezing while paused is checked by
`PlayerContractTest.countdownFreezesWhilePaused`. No TalkBack user tested any of this.

## 7. The original website is untouched

```sh
cd /home/elgan/dev/Renshuu-Islands
sha256sum -c SHA256SUMS                  # 66 of 66 files OK
# Build and test a copy, so nothing is written into web/:
T=$(mktemp -d); cp -a web data extract.mjs "$T"/; cd "$T/web"
node build.mjs && cmp dist/index.html /home/elgan/dev/Renshuu-Islands/web/dist/index.html
node --test
```

Results:

Output: `evidence/website-untouched.txt` (re-run after the last change to the app and scripts).

- **66/66 hashes OK.**
- The copy's build output is **byte-identical** to the shipped `web/dist/index.html`
  (10,065,981 bytes).
- `node --test` gave **113 tests, 113 pass, 0 fail**.

The Android build reads `data/` and writes only under `android/`.

## 8. Defects found by testing and review, and fixed

| Found by | Defect | Fix and proof |
|---|---|---|
| API 26 emulator | Crash at start-up on Android 8. `PatternSyntaxException` for `\p{IsHan}`, which the ICU engine there rejects. | All script classes use `\p{sc=Han}` and similar. `RegexCompatTest` runs on each device. |
| Instrumented test | The test's `MediaController` was built and awaited on the main thread, which deadlocked after 20 s. | It is now built on the main thread and awaited off it. |
| Instrumented test | JUnit 4 rejected `runBlocking` test methods with a non-void return type. | The methods are declared `: Unit`. |
| 200% font check | Navigation labels wrapped, and the landscape rail hid More. | See section 6. |
| Release walk | False `FAIL` on Backup, caused by the walker itself. | See section 5. |
| Security review | Any app on the device could send playback commands and read the current sentence, even with private lock-screen mode on. | Custom commands and extras go only to the app itself and the system media notification controller. |
| Security review | A crafted WAV reply from an online voice could overflow chunk offsets and crash the service. | Chunk offsets are `Long`. Covered by `ProviderAudioOverflowTest`. |
| Security review | An import could apply settings before the learner data commit had succeeded. | Learner data is replaced atomically first, then settings are applied. |
| Security review | Voice recordings were never deleted. | Recordings are deleted when the recorder closes. Reset also clears cached recordings, keys and consent. |
| Code review | One-off "speak" buttons could credit listening. | One-off plays carry no line id and never credit. |
| Parity check | `PARITY.md` listed a test for Reset that did not test Reset, and the import test did not assert that results and favourites survive. | Added `BackupImportTest.resetKeepsASafetyBackupThenClearsLearnerDataKeysAndRecordings` and the missing assertions. Every `pass` in `PARITY.md` is now checked against the XML by `tools/parity-check.py`. All 242 rows are confirmed (192 named tests, 47 whole suites, 3 device scripts), and a negative control with a renamed test fails as it should. |
| Website round trip | The app's Anki CSV lacked the UTF-8 BOM that the website adds to every export. | The BOM is now written; the files are byte-identical. See section 4. |
| Website round trip | Tapping the open Islands tab from an island page did not return to the map. | Fixed, with a UI test and a negative control. See section 4. |

## 9. Clean clone and exact output paths

The source is the Git repository (`README.md` at its root has the install command). To prove
the committed files are complete, they were committed to a scratch repository, cloned into an
empty temporary directory, and `./gradlew testDebugUnitTest assembleDebug --no-build-cache` was
run in the clone's `android/` with only `ANDROID_HOME` set and no `local.properties`. The result
was `BUILD SUCCESSFUL in 1m 17s`, and the debug APK has the same SHA-256 as the one in the
working tree (`ed15377e03c019788ba298c029f491ce8a3e6e7516bada31625cf234c24ad6c8`).
`sha256sum -c SHA256SUMS` passed in the clone, and `./install.sh` from the clone installed and
opened the app on the API 37 emulator. All of this is recorded in `evidence/clone-rebuild.txt`.

All paths are relative to `android/`:

| Output | Path |
|---|---|
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Release APK (unsigned, R8) | `app/build/outputs/apk/release/app-release-unsigned.apk` |
| Unit test XML and HTML | `core/build/test-results/test/`, `core/build/reports/tests/test/index.html`, `app/build/test-results/testDebugUnitTest/` |
| Lint report | `app/build/reports/lint-results-debug.html` |
| Instrumented results | `evidence/connected-emulator-5554/`, `evidence/connected-emulator-5556/`, log `evidence/connected-emulators.log` |
| Soak (final build) | `evidence/soak-final-api37/` |
| Soak (earlier build) | `evidence/soak-emulator-api37/` |
| Media keys | `evidence/media-keys-api37.txt`, `evidence/media-keys-api26.txt` |
| Website round trip, CSV, next day | `evidence/web-roundtrip-api26/`, `evidence/web-roundtrip-api37/` (and `.log`) |
| Island packs and Anki (section 9b) | `evidence/web-roundtrip-api26/`, `evidence/connected-emulator-5556-island-packs/` |
| Release walk and cold start | `evidence/release-walk-api26-final/` |
| Accessibility screenshots | `evidence/a11y-api37/` |
| Gate and release logs | `evidence/gradle-check.log`, `evidence/release-build.log` |
| Website untouched; clean clone rebuild | `evidence/website-untouched.txt`, `evidence/clone-rebuild.txt` |
| Docs | `docs/BUILD.md`, `docs/IMPORT.md`, `docs/TEST-RESULTS.md`, `docs/DEVICE-CHECKLIST.md`, `docs/KNOWN-GAPS.md`, `PARITY.md` |

## 9a. Change after the final run: online voice setup

On 20 December 2026 the Online voices screen was changed so that choosing a provider opens only
that provider's setup (agreement, key with a link to get one, voice and test). Lessons switch to
the provider as soon as its agreement and key are in place; until then they keep the current
voice. The new instrumented test `ProviderSetupTest.choosingGeminiOpensItsSetupAndSwitchesOnceReady`
checks this through the real screen without sending anything.

| Check | Result |
|---|---|
| `./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest` | BUILD SUCCESSFUL, lint "No issues found" |
| `connectedDebugAndroidTest` on API 37 (emulator-5554), 12:50:31 to 12:52:16 UTC | `tests="15" failures="0" errors="0"` |
| Negative control: the previous screen with the new test | fails with `AssertionError: no setup is open before a choice` |

The XML and log are in `evidence/connected-emulator-5554-provider-setup/`. The API 26 emulator
was not rerun for this change.

## 9b. Change after the final run: island packs and Anki

On 20 December 2026 islands gained a shared file format, the island pack
(`spec/island-pack/`), and an Anki export that replaces the Anki CSV. The app, the website and
KanaPanel write the same Anki file for the same lines. On Android an island's **More** menu has
**Export for Anki** and **Export island pack**, and Backup & restore has an **Island packs** card
(import a pack, export all personal islands, all personal islands for Anki).
`core/interop/IslandPack.kt` is a port of `web/src/pack.js`; both are checked against the same
conformance files in `spec/island-pack/examples/`.

| Check | Result |
|---|---|
| `./gradlew clean testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest --no-build-cache` | BUILD SUCCESSFUL. Core 33 suites, 286 tests, 0 failures (`IslandPackTest` 9/9, `IslandBuilderTest` 5/5); app unit 4/4; lint "No issues found" |
| Website `node --test tests/*.mjs` | 122 pass, 0 fail (113 before; `pack.test.mjs` and 4 new cases in `app.test.mjs`) |
| Instrumented tests on API 26 (emulator-5556), `am instrument -w -r` | `OK (15 tests)`. `connectedDebugAndroidTest` could not install the APK on this emulator and ran 0 tests (see KNOWN-GAPS, Release), so the installed APKs were run directly; log in `evidence/connected-emulator-5556-island-packs/instrument.log` |
| `tools/web-roundtrip/run.sh emulator-5556 evidence/web-roundtrip-api26` | Device 30/30 PASS (including the next-day reopen with `adb root`), website 7/7 PASS |
| ...the personal island's Anki file from the app against the website's | identical apart from the app name in the deck (`Shima Sanpo::` here, `Renshuu Islands::` on the website): 1081 and 1093 bytes |
| ...its island pack against the website's | same JSON apart from `exportedAt` and `app.name`, both with app id `renshuu-islands`, no byte order mark |
| ...`spec/island-pack/examples/kanapanel.json` through Import an island pack | "Island pack imported: 2 new islands, 3 sentences. 1 skipped." and My islands lists ほしの まち and Wind & Trees |
| JSON Schema 2020-12 (`jsonschema`) on both examples and both exported packs | all valid; a pack with `format` removed and an unknown `kind` gives 2 errors |
| Anki 26.11 Python backend (`Collection.import_csv`) on both example Anki files and the app's export | header read as tab, HTML, GUID column 1, deck column 2, tags column 3, note type Basic; 4 + 2 (1 updated, the shared KanaPanel GUID) + 3 new notes; importing all three again adds 0 notes (9 notes, 9 cards) |
| The website code and the Kotlin port on both examples | identical islands, sentences and skipped lines after the import |
| Negative control: one byte changed in `kanapanel.anki.txt` | the website conformance test and `IslandPackTest` each fail 1 case; restored with `cmp` |

The installed APK was compared by SHA-256 with the built one before and after the device run.
The build includes the practice features merged just before it (pull request #2). The API 37
emulator was not rerun for this change.

## 9c. Change after the final run: offline downloads

On 20 December 2026 Settings gained **Offline downloads**: tick levels (N5 to N2, and personal
islands when there are any) and download all of their speech with the voice and speed in use.
`core/offline/OfflineCatalog.kt` lists every clip the screens can speak from bundled content;
`OfflineDownloader.kt` renders the missing ones and keeps them; `app/offline/` runs it in a
`dataSync` foreground service. Kept clips are listed in `kept.txt` in the clip cache and are
never evicted or cleared by Clear audio cache. An island's menu item "Pre-render audio for
offline" became "Download island audio" on the same path. Exam "Hear options" now speaks the
number and the option as separate clips, so all of them can be downloaded.

| Check | Result |
|---|---|
| `./gradlew testDebugUnitTest :core:test lintDebug` | BUILD SUCCESSFUL, 329 tests, 0 failures (`OfflineCatalogTest` 7, `OfflineDownloaderTest` 6, `ClipCacheTest` 3); lint 0 issues |
| `OfflineCatalogTest` on the real content | every built-in line, word, kanji cue, exam script, Read aloud, option (in reverse order) and explanation is in its level's download. N5 10,151 clips, N4 13,751, N3 20,982, N2 25,151 |
| Download N5, API 26 emulator (`ri_api26 -read-only`), device voices at 90% | 10,151 of 10,151 clips in about 18 minutes, 984 MB on disk (the screen estimated 1.1 GB); "Offline audio ready" notification; the screen then reads "All 10,151 clips downloaded" |
| ...with the display off (`KEYCODE_SLEEP`) | 2,101 clips in 90 s while `mWakefulness=Asleep`, partial wake lock `ShimaSanpo:offline-download` held |
| Playback after the download | an N5 island played for 15 to 20 s with 0 TTS synthesis requests; negative control at 100% speed (not downloaded): 3 requests in 15 s; back at 90%: 0 |
| Cancel in the screen, then Download again | "Download stopped" card with the count kept; the next run started from that count |
| Clear audio cache | ordinary cache removed, all 10,855 kept clips stayed |
| Remove downloads (confirmed) | speech folder from 1,028,692 KiB to 1,028 KiB, `kept.txt` deleted |
| Island menu, Download island audio | 93 clips; notification "Meeting your neighbours: 93 clips are on this phone." |
| Exam N5 practice, Hear options | 8 clips (4 numbers, 4 options) spoken, no "Audio did not finish" warning |
| API 37 (temporary AVD from `android-37.0;google_apis_playstore`) | `dataSync` service `isForeground=true`, no SecurityException; island download finished; notification Cancel stopped the service and the count; resume continued from 1,763 |
| Offline downloads screen at font scale 2.0, dark | no words broken, all rows readable |

Not verified: an online voice (needs the owner's key and is billed), a download long enough to
reach Android 15's six-hour `dataSync` limit, and the owner's phone.

## 10. Not verified

See `KNOWN-GAPS.md`. In short, the following were not verified:

- A physical phone.
- Real wired or Bluetooth headset buttons, and real calls.
- OEM battery savers.
- Real online voice and AI services. Only local mock servers were used.
- On-device speech recognition quality.
- A TalkBack user going through the app.
- "Reopen tomorrow" after a real overnight gap. The day change was simulated by moving each
  emulator's clock forward 24 hours (section 4).

`DEVICE-CHECKLIST.md`, `tools/device-soak.sh`, `tools/media-keys.sh` and
`tools/web-roundtrip/run.sh` are ready for a phone.
