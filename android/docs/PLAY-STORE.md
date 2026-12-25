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
| Repository | <https://github.com/elgansayer/shima-sanpo> (renamed from `renshuu-islands`; GitHub redirects the old address). |
| Version codes | `major × 10000 + minor × 100 + patch`, so v1.0.0 is 10000. |

Everything the console asks for is drafted in [`PLAY-CONSOLE-ANSWERS.md`](PLAY-CONSOLE-ANSWERS.md).
Items marked **you** need the account owner.

## 1. Developer account (you)

On 25 December 2026 the app was created in the console and 1.0.0 (10000) was released to the
internal testing track, with the owner's accounts as its only testers. The console's setup
checklist is complete: every declaration, the content rating and the store listing are saved.
Nothing has been sent for review. Next is the closed test: choose countries, create the release,
add at least 12 testers ([`TESTER-INVITE.md`](TESTER-INVITE.md)) and send the app for review. The
console keeps **Send app for review** locked; the closed test is the next step it lists.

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

## 2. Name and brand

- [ ] **You:** trademark search for "Shima Sanpo" and 島散歩 on the UK IPO, EUIPO, USPTO and
  J-PlatPat registers. A web search on 20 December 2026 found no app with this name; "Sanpo:
  Japanese Walking" (`com.hopper.sanpo`) is a walking-fitness app with a different name.
- [x] New launcher icon, adaptive and themed (monochrome): an island with a walking trail, sea
  and sun. Master artwork in `store-art/icon.svg`.

## 3. Release build

- [x] Package, application id, app name and exported file names renamed.
- [x] Upload keystore created outside the repository: `~/.config/shima-sanpo/upload-keystore.jks`
  (alias `upload`, PKCS12, RSA 4096, valid 30 years). Its password is in
  `~/.config/shima-sanpo/upload-key.txt`, and `~/.gradle/gradle.properties` supplies the
  `ri*` signing properties, so `bundleRelease` on this computer signs with it.
  Upload certificate SHA-256:
  `76:0C:A3:36:05:34:CD:DD:11:8A:4D:70:E8:9E:F2:A1:E9:B3:EE:2A:9A:2E:7E:A1:49:26:85:60:65:D4:9A:4D`.
- [ ] **You:** back up the keystore and its password file somewhere other than this computer
  (a password manager is ideal). With Play App Signing a lost upload key can be reset, but only
  through Google support.
- [ ] **You:** enrol in Play App Signing when creating the app (the default). Google then holds
  the app signing key.
- [x] Bundle build: `./gradlew bundleRelease -PriVersionCode=10000 -PriVersionName=1.0.0`.
  Play takes app bundles (`.aab`), not APKs.
- [x] GitHub Actions: `.github/workflows/android.yml` runs unit tests, lint, the debug APK and
  the release bundle on every pull request and push to `main`. `.github/workflows/release.yml`
  builds the bundle for a `v*` tag and keeps it as a workflow artifact. It signs the bundle only
  if the repository has the secrets `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_KEYSTORE_PASSWORD`,
  `UPLOAD_KEY_ALIAS` and `UPLOAD_KEY_PASSWORD`; none are set, so the signing key never leaves
  this computer unless you add them.
- [ ] After the first upload, check 16 KB page-size support in the console's app bundle
  explorer. The bundle carries two AndroidX native libraries (`libandroidx.graphics.path.so`,
  `libdatastore_shared_counter.so`) for four ABIs.
- [x] Smoke-test the shrunk release build, because R8 can strip code that only reflection uses.
  On 25 December 2026 the signed 1.0.0 bundle (commit `bcc2f37`), installed with
  `make install-bundle` on an API 37 emulator, opened all five tabs, played a lesson with the
  screen locked and ran an offline download with no crash. A physical phone is still to do.

## 4. Policy work in the app

- [x] **AI-generated content.** Every AI output has a **Report** button: Coach suggestions and
  replies, memory hooks (Lab and Vocabulary), Lab questions, a newly generated island, and
  **Report AI content** in a personal island's menu. The item is hidden or removed at once and a prefilled GitHub issue (template
  `ai-content-report.yml`, label `ai-report`) opens in an in-app browser tab. The Gemini system
  instruction now forbids sexual, hateful, harassing, violent, self-harm and dangerous content.
  Limitation: sending the report needs a GitHub account and the issue is public; the dialog says
  so. Once you have a public contact email, an email option could be added.
- [x] **Foreground service declaration.** Description drafted in `PLAY-CONSOLE-ANSWERS.md`.
  Demo videos recorded on 25 December 2026 from the release build, kept outside the repository:
  `~/.config/shima-sanpo/fgs-mediaPlayback-demo.mp4` and `fgs-dataSync-demo.mp4` (no sound).
  Both are on YouTube as unlisted videos and the declaration is saved in the console.
- [x] **Privacy policy** at <https://elgansayer.github.io/shima-sanpo/privacy/> (GitHub Pages
  from `docs/`), linked from Settings > Privacy policy in the app.
- [x] **Data safety form.** Answers drafted from an audit of every network call, permission and
  SDK. Deletion is complete in the app: Reset, then the new **Delete safety backups** button.
- [x] **Content rating** (Everyone, PEGI 3) and **target audience** (13 and over) saved.
- [x] **JLPT wording.** The title and icon avoid "JLPT"; the About text, website and store
  description say the app is not affiliated with the Japan Foundation or JEES.
- [x] **Course data provenance.** No source dataset is named anywhere in the code or docs. The
  glosses in `words.json` and `characters.json` do not follow JMdict or KANJIDIC wording
  (no semicolon-separated senses, paraphrased "X or Y" glosses, two or three curated meanings
  per kanji), the sentences are template-generated rather than Tatoeba, and the papers are
  described as original forms. No attribution appears to be required. Not provable from the
  repository alone: if you know any list was pasted in from JMdict, KANJIDIC or a Tanos list,
  add an EDRDG or Tanos credit to the About text.

## 5. Real-device verification

`KNOWN-GAPS.md` lists what only ran on emulators. Before production:

- [ ] **You:** work through `DEVICE-CHECKLIST.md` on a physical phone: screen-off playback for
  an hour, wired and Bluetooth buttons, a real phone call, the manufacturer's battery saver.
- [ ] **You:** TalkBack and 200% font pass on the phone.
- [ ] Move your own progress from the old debug install (`com.elgansayer.renshuuislands`) to
  the new app id: in the old app choose More > Backup & restore > Android backup, then import
  that file in Shima Sanpo from the same screen. The backup format id is unchanged, so old
  Android backups still import.

## 6. Store listing

Listing files use the fastlane layout in `fastlane/metadata/android/en-GB/`, ready for manual
copying and for `make listing`.

- [x] Title, short description (79 characters) and full description.
- [x] App icon 512 × 512 and feature graphic 1024 × 500, rendered by `store-art/render.sh`.
- [x] Phone screenshots (1080 × 2160) in `images/phoneScreenshots/`.
- [ ] **You:** category Education, contact email, privacy policy URL.

## 7. Publishing from this computer

The root `Makefile` drives releases; `make help` lists every target. `VERSION` defaults to the
patch after the last `vX.Y.Z` tag (1.0.0 before the first tag).

A release is two commands:

1. `make prepare` runs the unit tests and lint, installs the current code on the phone and
   retakes the store screenshots there (`make screenshots`; `SCREENSHOTS=0` skips it), drafts
   the release notes (`make changelog`) and builds the signed bundle. The screenshots come from
   `android/tools/store_shots.py`: it switches the phone to dark mode, a 1080 × 2160 screen and
   a clean status bar, captures Islands, Player, Course journey, Vocabulary and Kanji journey,
   and restores the phone afterwards. It also works on a fresh install (it scrolls to "Start
   learning") and on Android 8 emulators, whose captures keep the physical height with the
   screen centred between bars: it crops those (needs Pillow). Unlock the phone first: the tool
   refuses a locked phone, and keeps the screen on while it runs. Leave the phone alone, and
   stop anything else using it over adb, until it finishes. It waits up to 30 seconds for the
   app's first screen and, if a step fails, prints what was on screen. An emulator started with
   wiped data opens Google's own setup screens during its first minute, which push the app
   away: let it settle before running. The notes come from `android/tools/changelog.py`: the
   titles of pull requests merged since the last tag that changed app or course code, within
   Play's 500 characters. An existing notes file is kept (`FORCE=1` redrafts). Rewrite the
   draft for learners, then commit the store files through a pull request.
2. `make release TRACK=internal` (add `STATUS=draft` while the app has never been published)
   refuses to run with uncommitted store files, then uploads the bundle with its notes,
   uploads the listing and screenshots, and tags `vVERSION`.

The single steps:

- `make bundle VERSION=x.y.z` builds the signed bundle into `dist/` and prints its signing
  certificate.
- `make publish VERSION=x.y.z TRACK=internal` builds it and uploads it with
  `android/tools/play_publish.py` (Play Developer API). The release notes come from
  `fastlane/metadata/android/en-GB/changelogs/<version code>.txt`. `TRACK` is `internal`,
  `alpha` (closed), `beta` (open) or `production`; for a staged rollout add
  `STATUS=inProgress FRACTION=0.1`.
- `make listing IMAGES=1` uploads the listing text, icon, feature graphic and screenshots.
- `make install-release VERSION=x.y.z` installs the shrunk release build on a phone, to check
  R8 did not strip anything.
- `make install-bundle VERSION=x.y.z` builds the bundle and installs it with
  [bundletool](https://github.com/google/bundletool), split for the connected phone the way
  Play delivers it. bundletool is expected at `~/.local/opt/bundletool/bundletool.jar`
  (or pass `BUNDLETOOL_JAR=path`); it signs the split APKs with the upload key from
  `~/.gradle/gradle.properties`.
- `make tag VERSION=x.y.z` tags the release, and GitHub Actions builds the bundle as well.

One-time setup (**you**):

- [x] First bundle. The app has to be created in the console, but on 25 December 2026 the API
  accepted its first bundle with `--status draft`; the draft was then rolled out in the console.
- [x] Service account: Google Cloud project `shima-sanpo-play` with the Google Play Android
  Developer API on, and service account
  `play-publisher@shima-sanpo-play.iam.gserviceaccount.com`. Its JSON key is at
  `~/.config/shima-sanpo/play-service-account.json` (`chmod 600`; pass `PLAY_KEY=path` to use
  another). Made with:

  ```sh
  gcloud projects create shima-sanpo-play
  gcloud services enable androidpublisher.googleapis.com --project shima-sanpo-play
  gcloud iam service-accounts create play-publisher --project shima-sanpo-play
  gcloud iam service-accounts keys create ~/.config/shima-sanpo/play-service-account.json \
    --iam-account play-publisher@shima-sanpo-play.iam.gserviceaccount.com
  ```

- [x] Play Console > Users and permissions > Invite new users: add the service account email,
  and under App permissions give it Shima Sanpo with the release-to-testing-tracks,
  manage-testing-tracks and edit-store-listing permissions; add release-to-production when
  ready. The console's exact wording changes now and then. No Cloud project linking is needed.
- [ ] While the app has never been published, Play only accepts draft releases through the API:
  use `STATUS=draft` and roll the draft out in the console.

`make test-publish` checks the upload script offline against a mock Play API, including the
service-account sign-in. Live, the bundle upload works. `make listing` failed with HTTP 403 on
commit while the app was an unpublished draft: the service account does not have "Edit and delete
draft apps", left off because it also allows deletion. The listing was entered by hand instead.

## 8. Release tracks

1. **Internal testing.** Upload the first bundle by hand in the console. Up to 100 testers, no
   review wait.
2. **Closed testing**, if the rule in section 1 applies: at least 12 real people on Android
   phones, opted in for 14 consecutive days, using the app. Emulators and duplicate accounts do
   not count, and applications from tests nobody used get rejected.
3. **Apply for production.** Review usually takes up to 7 days.
4. **Staged rollout**: `make publish VERSION=x.y.z TRACK=production STATUS=inProgress FRACTION=0.1`.

Expected time from start to production: about a week of preparation, the 14-day closed test,
then up to a week of review.
