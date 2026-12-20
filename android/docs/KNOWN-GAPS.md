# Known gaps and unverified areas

This lists what the Android app does not yet do, what differs from the website on purpose, and
what has not been verified. `PARITY.md` has the item-by-item table; rows marked `MISSING` there
are summarised here.

## Not verified

- **Physical device.** No physical phone was available. Everything was tested on emulators only:
  Android 17 (API 37, x86_64, Google Play image) and Android 8.0 (API 26, x86_64, Google APIs
  image). `DEVICE-CHECKLIST.md` and `tools/device-soak.sh` are ready for a phone, but every
  hardware item is **unverified**: wired and Bluetooth buttons, real phone calls, OEM battery
  savers, and lock-screen rendering on a real launcher.
- **Real headset events.** Pause, resume, next and previous were tested with the display off.
  The instrumented test uses a `MediaController`. `tools/media-keys.sh` sends key events through
  the system's media button routing, the path a headset button takes. It passed 7/7 on both
  emulators. "Becoming noisy" (unplugging headphones) and call audio focus are handled by
  ExoPlayer and passed to the engine as pause reasons, but no real headset or call was used.
- **"Reopen tomorrow" on a real calendar day.** This was checked on both emulators with
  `tools/web-roundtrip/run.sh`. The app was force-stopped, the device clock was moved forward
  24 hours, and the app was reopened. On API 26 the clock was set with `adb root`; on the API 37
  Google Play image, which has no root, a telephony time suggestion was injected with
  `cmd time_detector`. A real overnight gap on a phone, with the process killed by the system
  rather than by `am force-stop`, was not tested.
- **Website backups from real learners.** The import was tested with a real backup file that
  the shipped website itself exported, made from synthetic activity in headless Chrome. It was
  imported through the system file picker. As the brief asks, no learner's own backup was used.
  Backups with years of history and every feature in use were not tried.
- **Online services.** No real Gemini, OpenAI, ElevenLabs or Azure request was made. Every
  adapter is tested against a local mock server on 127.0.0.1. On both emulators, `AiFlowTest`
  drives the real Lab and Coach screens against a mock Gemini server on the device, so the path
  from the button to the saved island or sentence is covered; the live service is not. The Gemini
  model and API revision names are copied from the website code and could not be checked against
  the live service.
- **On-device speech recognition.** The mic check and transcription use Android's
  `SpeechRecognizer`, preferring the on-device recogniser. Their behaviour depends on the
  phone's recogniser and Japanese model, which were not exercised in tests.
- **Shorts-review features (December 2026).** The speaking break, answer timer, question and
  answer drill, repeat-until-clean rounds, listening log, sticky-word hooks, practice minutes and
  reminder have core unit tests and were opened on the API 37 emulator. The AI list translation,
  topic questions and "Add all corrections" were tested only against a local mock server, not the
  live Gemini service. Hands-free Coach conversation depends on the phone's speech recogniser and
  was not tried with real speech.
- **Accessibility on hardware.** 200% font and landscape were checked with screenshots on the
  emulator, and two layout defects were fixed (see `TEST-RESULTS.md` section 6). TalkBack
  labels, 48 dp targets and countdown announcements were checked by code review only, not by a
  TalkBack user on a phone.
- **Anki apps.** The Anki export was checked with the Anki 26.11 Python backend, which
  desktop Anki uses for File → Import, not by importing through the desktop window or
  AnkiDroid. KanaPanel does not write island packs yet, so its side was tested with the
  spec's example pack only.

## Platform limits

- **British English voice on the emulator.** The Android 17 emulator has Google offline voices
  for ja-JP and en-US but no offline en-GB pack. English then uses the installed English voice.
  The voice screen says so ("No British English voice installed, so … is used"). Japanese is
  never read with an English voice. That rule is tested.
- **Playback resumption after the process is killed.** If Android kills the app while paused,
  a headset Play press does not restart it, because Media3's playback-resumption receiver is
  not implemented. Opening the app restores the exact island and line.
- **Local voice servers.** VOICEVOX and AivisSpeech only work with a server on the phone's own
  loopback address (for example Termux, or `adb reverse` for testing). Other local-network
  addresses are refused, as in the website's importer.

- **Reminders may arrive late.** The daily reminder and the "listening time is up" notice use
  inexact alarms, so the app needs no exact-alarm permission. Android may deliver them a few
  minutes late (for a 5-minute listening timer, up to about 3¾ minutes late; at most 10 minutes).
  While a listening timer runs, a silent notification shows the exact time left. The daily
  reminder fires even if you already practised that day.
- **Hands-free Coach needs the screen on.** The microphone stops when the app leaves the
  screen, so hands-free conversation keeps the screen awake while it is on.

## Intentional differences from the website

- No 30-line or 15-minute limit for screen-off listening. The player renders a rolling window,
  plays speech and real silence on one Media3 timeline, and runs until the route ends or the
  sleep timer stops it. Audio export stays finite: one island at a time, as WAV.
- Speed is applied when speech is rendered, not by changing playback rate.
- An online voice that fails shows an error card with Retry instead of silently falling back to
  the device voice.
- One-off "speak" buttons (replay, word, English, "Play the model") never count as listening, as
  on the website. Only the player, loops, stories, the course audio and listening drills credit
  completed Japanese speech, and listening never marks a line as known.
- Exam "Hear options" speaks each number ("1番。") and its option as two clips; the website speaks
  them as one. The options are shuffled per sitting, so only separate clips can be downloaded for
  offline use.
- Offline downloads (Settings) render whole levels ahead with the voice and speed in use and keep
  them out of the cache limit. They are 16-bit WAV, so the whole course is large (estimated 1.1 GB
  for N5 up to about 5 GB for N2 at 90% speed). Coach and Lab speech is made by AI on demand and
  is never downloaded.
- A website import keeps this phone's voice choices and takes everything else from the file.
- Reset also removes online voice and AI keys and consent. Keys are never in backups, so a later
  Restore does not bring them back.
- AI features use Gemini only, as on the website, but with their own consent, separate from the
  voice consent.
- Native-only additions from the December 2026 shorts review (see `docs/SHORTS-REVIEW.md`):
  speaking breaks, the answer timer and "said at once" count, question and answer recall,
  repeat-until-clean rounds, the native-listening log, sticky-word memory hooks, practice minutes
  with a minutes goal, a daily reminder, AI list translation, topic questions, hands-free Coach and
  "Add all corrections". Their data is saved in backups (`listening`, and extra fields in `walk`,
  `settings`, `progress`, `activity` and `dictionary`). The website ignores these fields, so a
  backup that goes through the website loses them.

## Not yet ported or partial

- **Exams:** links to outside resources show as plain text. A timed section's expiry is checked
  only while the exam screen is open. "View results" on the Progress card opens the Exam centre
  rather than that specific result.
- **Course journey:** outside links (official workbooks, Irodori, Tadoku) show as plain text.
  Build, Personalise and New island from inside the course are hidden; use More > New personal
  island. "Practise these lines" in sentence search is hidden. Related words and the due-words
  daily fallback from the vocabulary module are not shown in the course. Word tokens show kana only.
- **Island lessons:** the Study, Pattern and Story resume point inside an island is not saved
  (the player bookmark is). "Prepare this session" for screen-off audio is not offered on Study
  or Patterns; use the player instead. There are no keyboard shortcuts. Pattern text shows kana
  under the written form rather than per-kanji furigana.
- **Vocabulary and kanji:** kana-first furigana is used in the meaning drill only. Back in the
  kanji journey goes up one level at a time. The standalone kanji screen has no "Open island"
  on example lines, and opening an island from the vocabulary does not jump to the line.
- **Coach:** "Record & transcribe" only transcribes. There is no "Listen to my take", because
  recording and recognition cannot reliably share the microphone. The Lab's word-review
  grading buttons are not ported.
- **Tests:** a few website test cases have no native counterpart yet (listed under "Missing in
  native" in `PARITY.md`). Mostly these are UI-only behaviours, such as `test-english`,
  `token-english`, the island picker popover and individual settings toggles.

## Release

- The release APK is built unsigned (`app-release-unsigned.apk`). Signing is configured only
  through properties supplied outside source control. No production release has been signed.
- For a local smoke test, the minified release build was signed with the standard Android debug
  key in `/tmp`, installed on the API 26 emulator after clearing its data, and walked with
  `tools/ui-walk.py`. All 15 checked screens opened (the four tabs and all 11 More
  destinations, including Backup & restore) with no crash, after onboarding from a clean start. That debug-signed copy is not a
  deliverable and was uninstalled.
- `connectedDebugAndroidTest` can print `BUILD SUCCESSFUL` when the APK failed to install and no
  test ran. This happens whenever the app is already installed, because this AGP test runner
  does not replace it; uninstall it first. Check the test count
  in the result XML; see `TEST-RESULTS.md` section 2. On the API 26 emulator on 20 December 2026
  it failed even after uninstalling (`INSTALL_FAILED_VERSION_DOWNGRADE`); installing both APKs with
  `adb install -r -t` and running `adb shell am instrument -w -r
  com.elgansayer.shimasanpo.test/androidx.test.runner.AndroidJUnitRunner` ran every test
  (`TEST-RESULTS.md` section 9b).
