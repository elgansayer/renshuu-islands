# Google Play release plan

Shima Sanpo (島散歩, "island walk") is the store name of the app formerly called Renshuu
Islands. "Renshuu" is the name of an established Japanese-learning service (renshuu.org), so
the old name was dropped before the first upload.

Decisions made on 20 December 2026:

| Decision | Choice |
|---|---|
| Store name | Shima Sanpo. Store title: "Shima Sanpo: Japanese by Ear" (28 of 30 characters). |
| Application id | `com.elgansayer.shimasanpo`. It can never change after the first upload. |
| Price | Free, no ads, no in-app purchases. A free Play app can never become paid. |
| AI and online voices | Bring your own key, as now. The developer runs no server. |

## 1. Developer account

- [ ] Sign in at <https://play.google.com/console> with the Google account you want to publish
  under. If the console offers to create a developer account, none exists yet: register as a
  personal developer (US$25 once, identity and phone verification).
- [ ] Choose a public developer name and a public contact email. Both appear on the store page;
  a dedicated address keeps a personal inbox off the listing.
- [ ] Find out whether the closed-testing rule applies. Personal accounts created after
  13 November 2023 must run a closed test with at least 12 testers who stay opted in for 14
  days in a row before they can apply for production. Organisation accounts and older personal
  accounts are exempt. The console dashboard shows the closed-testing tasks when the rule
  applies. Source: [Play Console Help 14151465](https://support.google.com/googleplay/android-developer/answer/14151465).

## 2. Name checks

- [ ] Trademark search for "Shima Sanpo" and 島散歩: UK IPO, EUIPO, USPTO and J-PlatPat. A
  web search on 20 December 2026 found no app with this name; "Sanpo: Japanese Walking"
  (`com.hopper.sanpo`) is a walking-fitness app with a different name.
- [ ] New launcher icon and adaptive icon to match the name.

## 3. Release build

- [x] Rename the package, application id, app name and exported file names (this change).
- [ ] Create an upload keystore outside the repository and back it up in two places. Supply it
  with the `riStoreFile`, `riStorePassword`, `riKeyAlias` and `riKeyPassword` properties
  (`docs/BUILD.md`). Never commit it.
- [ ] Enrol in Play App Signing when creating the app. Google then holds the app signing key and
  a lost upload key can be reset.
- [ ] Build the bundle: `./gradlew bundleRelease -PriVersionCode=N -PriVersionName=X.Y.Z`. Play
  takes app bundles (`.aab`), not APKs. Every upload needs a higher version code.
- [ ] Confirm 16 KB page-size support in the console's app bundle explorer. The bundle carries
  two AndroidX native libraries (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`)
  for four ABIs.
- [ ] Smoke-test the shrunk release build on a device (`tools/ui-walk.py`), because R8 can strip
  code that only reflection uses.

## 4. Policy work in the app

- [ ] **AI-generated content.** Lab and Coach generate text from the learner's prompts with
  Gemini or OpenAI. Play's AI-generated content policy requires a way to report or flag offensive
  output without leaving the app. Add a "Report this" action on each generated island and
  sentence. A contact email on a settings screen does not meet the rule.
- [ ] **Foreground service declaration.** Playback runs as a `mediaPlayback` foreground service.
  The console asks for a description and a short video showing playback continuing with the
  screen locked.
- [ ] **Privacy policy** at a public URL (for example GitHub Pages from this repository). It
  must cover: microphone use for recording and speech checks; recordings and progress staying
  on the device; API keys stored only on the device in the Android keystore; text sent only to
  the provider the learner chooses and only after they agree; on-device or system speech
  recognition; no analytics, no ads, no accounts.
- [ ] **Data safety form.** Draft the answers from an audit of every network call and
  permission. Declare conservatively where the system speech recogniser may send audio to
  Google.
- [ ] **Content rating** (IARC questionnaire) and **target audience** of 13 and over, so the
  Families policy does not apply to the AI features.
- [ ] **JLPT wording.** "JLPT" is a trademark of the Japan Foundation and JEES. Keep it out of
  the title and icon. Describe the levels as "N5 to N2" and state that the app is not affiliated
  with either body. The app's About text already calls the levels practice bands.
- [ ] **Course data provenance.** Record where `data/words.json` (5,602 words) and
  `data/characters.json` (kanji glosses) came from. If they derive from JMdict or KANJIDIC, the
  app must show EDRDG attribution and those files are under CC BY-SA.

## 5. Real-device verification

`KNOWN-GAPS.md` lists what only ran on emulators. Before production:

- [ ] Work through `DEVICE-CHECKLIST.md` on a physical phone: screen-off playback for an hour,
  wired and Bluetooth buttons, a real phone call, the manufacturer's battery saver.
- [ ] TalkBack and 200% font pass on the phone.
- [ ] Move your own progress from the old debug install (`com.elgansayer.renshuuislands`) to
  the new app id: in the old app choose More > Backup & restore > Android backup, then import
  that file in Shima Sanpo from the same screen. The
  backup format id is unchanged, so old Android backups still import.

## 6. Store listing

- [ ] Short description (80 characters) and full description (4,000 characters).
- [ ] App icon 512 × 512, feature graphic 1024 × 500, at least two phone screenshots.
- [ ] Category Education, contact email, privacy policy URL.

## 7. Release tracks

1. **Internal testing.** Upload the first bundle by hand in the console. Up to 100 testers, no
   review wait.
2. **Closed testing**, if the rule in section 1 applies: at least 12 real people on Android
   phones, opted in for 14 consecutive days, using the app. Emulators and duplicate accounts do
   not count, and applications from tests nobody used get rejected.
3. **Apply for production.** Review usually takes up to 7 days.
4. **Staged rollout**, then later uploads can be automated (Gradle Play Publisher or fastlane
   with a service account).

Expected time from start to production: about a week of preparation, the 14-day closed test,
then up to a week of review.
