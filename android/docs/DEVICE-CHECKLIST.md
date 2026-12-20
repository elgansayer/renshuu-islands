# Device test checklist

Use this list on a physical phone before relying on a build. Each step names the acceptance
journey it proves. Record the device model, Android version, app version
(Settings > Apps > Shima Sanpo) and the result of every step.

**Status:** no physical device was available while building this version. Every step below is
**unverified on hardware**. The emulator results are in `TEST-RESULTS.md`.

## Automated part

Connect the phone with USB debugging on and run, from `android/`:

```sh
adb uninstall com.elgansayer.shimasanpo    # the test runner will not replace an installed app
./gradlew connectedDebugAndroidTest           # instrumented tests (playback journey, import, migration, UI, builder, exams, AI on a mock server)
tools/device-soak.sh -m 60 --offline --apk app/build/outputs/apk/debug/app-debug.apk
tools/media-keys.sh                             # right after the soak, display off
python3 tools/ui-walk.py SERIAL --shots walk/   # opens every main screen, reports crashes
tools/web-roundtrip/run.sh SERIAL               # website backup -> phone (file picker) -> website
```

`web-roundtrip/run.sh` makes a real website backup from synthetic activity in headless Chrome.
It imports the backup on the phone through the system file picker and checks the preview and
the resume point. It also compares the island's Anki CSV with the website's and saves a Website
backup back through the save dialog, then checks that the website restores it. On a phone
without root, the script moves the clock a day forward with a `cmd time_detector` telephony time
suggestion (Android 12 and later, with automatic time on) and puts it back afterwards. If the
phone refuses that, the step is reported as SKIPPED: set the date forward in system settings and
reopen the app by hand (see the manual steps).

`device-soak.sh` opens the player, taps Play, turns the display off with `KEYCODE_SLEEP`,
and samples `dumpsys media_session` and `dumpsys power` every 5 minutes for 60 minutes. It then
saves `dumpsys media_session`, `audio`, `power` and `activity services`, plus screenshots, in
`soak-<time>/`, and prints PASS or FAIL lines. Add `--doze` to force Doze while the screen is
off. With `-s SERIAL` you can pick one device when several are connected.

`media-keys.sh` sends play, pause, next and previous through the system's media button routing
(the path a headset button takes) with the display off. It checks that a pause in the answer
gap holds for 30 s without auto-resume, that play resumes the same sentence, and the two cases
of previous. It does not replace pressing a real headset button (see the manual steps).

## Manual steps

### 1. First run and voices
- [ ] Uninstall any older build, install, open. The voice check lists Japanese (ja-JP) and
      English (en-GB) with a ready or missing state for each.
- [ ] Tap **Play sample**. You hear おはようございます。 and then "Good morning." Tap it again
      and it replays.
- [ ] Remove the Japanese voice data in the system TTS settings, then return to the app. It
      shows the voice as missing, explains how to install it, and offers **Install voice
      data**. Install it, return, and the card turns ready without restarting the app.
- [ ] Start a lesson, then remove a voice mid-way. The player stops with an error card. Tap
      **Retry** after reinstalling and the same line plays. The bookmark has not moved.

### 2. Guided bilingual practice
- [ ] Open an N5 island and tap **Play**. With a stopwatch, check Japanese, about 2 s pause,
      English meaning, a 5 s answer gap with a visible countdown, Japanese answer, about 2 s
      pause, next line.
- [ ] With TalkBack on, the countdown is not read out every second.
- [ ] Long sentences get a longer speaking gap.

### 3. Screen off, no network
- [ ] Turn on airplane mode. Start playback and press the power button. Listen for at least
      60 minutes. Playback crosses several island boundaries without stopping.
- [ ] The lock screen shows the island, the line and the transport controls. With the
      lock-screen text set to **Island and line only** (Settings), no sentence text is shown.
- [ ] Settings > Battery > the app is **not** set to Unrestricted. Playback still runs.

### 4. Pause, skip, resume
- [ ] With wired or Bluetooth headphones, press pause during the answer gap. Wait 30 s and
      press play. The remaining gap plays, then the answer.
- [ ] From the lock screen, skip to the next line, then go back. Previous within the first 3 s
      of a line goes to the previous line. Later than that, it restarts the current line.
- [ ] Unplug the headphones while playing. Playback pauses and stays paused.
- [ ] Take a phone call while playing. Playback pauses during the call and does not resume on
      its own after an explicit pause.
- [ ] Swipe the app away while paused, then reopen it. It shows the same island and sentence.
- [ ] Stop, then reopen the next day. **Continue** starts from the bookmark.
- [ ] Set the sleep timer to **End of island**. Playback stops at the island boundary.

### 5. Import a website backup
- [ ] Export a backup from the website (Settings > Your data > Export backup) and copy it to
      the phone.
- [ ] More > Backup & restore > Choose a file. The system file picker opens. The preview shows
      counts and the bookmark.
- [ ] Import. Personal islands and results are present. The player resumes from the imported
      bookmark. A safety backup is listed.
- [ ] Import the same file again. Nothing is duplicated.

### 6. Offline downloads
- [ ] Settings > Offline downloads. Each level shows its clip count, how many are on the phone
      and the size still to download. With an online voice it also shows the characters to send.
- [ ] Tick N5 and press Download. A "Downloading audio for offline use" notification shows the
      count and a Cancel button. Lock the phone for a few minutes: the count keeps rising.
- [ ] Cancel from the notification, then press Download again: it carries on from the same count.
- [ ] When it finishes, N5 reads "All 10,151 clips downloaded". Turn on aeroplane mode and play an
      N5 island, a dictionary word and an exam's Hear options: each starts at once.
- [ ] Settings > Clear audio cache leaves "Downloaded audio" unchanged. Remove downloads empties it.

### Accessibility and layouts
- [ ] Set the system font size to the largest and display size to large. All screens remain
      usable with no clipped buttons.
- [ ] Rotate to landscape on the player and on an island. On a tablet or a wide window,
      navigation moves to a side rail.
- [ ] With TalkBack, every button has a label and every switch reads its state.
