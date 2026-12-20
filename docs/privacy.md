---
title: Privacy policy
permalink: /privacy/
---

# Shima Sanpo privacy policy

Effective 20 December 2026. This policy covers the Shima Sanpo Android app
(`com.elgansayer.shimasanpo`), published by its developer on Google Play and GitHub
(`elgansayer`).

## The short version

Shima Sanpo has no account, no analytics, no advertising and no server of its own. Your
progress stays on your phone. Nothing leaves the phone unless you turn on an optional online
feature and agree to its terms, and then only to the service you chose.

## What stays on your phone

- **Progress and study data:** islands, lines, answers, daily activity, personal islands
  and sentences, memory notes and settings. They are stored in the app's private storage.
- **API keys** for optional online services. They are encrypted with a key held in the Android
  Keystore, kept in storage that is never backed up, and never included in exports.
- **Recordings** you make to compare your speaking. They are temporary files in the app's
  private cache, replaced by your next take and deleted when you leave the screen. They are
  never uploaded.
- Android cloud backup and device-to-device transfer are turned off for the app.

## When something leaves your phone

Each of these is off until you turn it on and agree to its terms in the app.

- **Online voices** (Google Gemini, OpenAI, Microsoft Azure Speech, ElevenLabs). The text of
  the lines you play, or download for offline use, is sent to the provider you chose, using
  your own API key, over HTTPS.
  No audio and no progress is sent. The provider's own terms and privacy policy apply.
- **AI helper** (Google Gemini) in the Coach and the Lab. Only the text you choose to send is
  sent: a topic, a pasted transcript, your typed or transcribed kana, or a word and its meaning,
  plus your study level. Requests ask Google not to store them (`store: false`). Google's terms
  apply.
- **Local voice servers** (VOICEVOX, AivisSpeech). These must run on the phone itself; text
  goes only to that local address.
- **Speech recognition** in the Coach and speaking checks. The microphone is used only while you
  record. The app uses your phone's speech recogniser, on the device when the phone supports it.
  If your phone only offers an online recogniser, it stays off until you agree; your phone's
  recognition service (usually Google) then processes the audio under its own terms. The app
  receives only the text.
- **Reports about AI content.** If you report AI output, the app hides it on your phone and
  opens a prefilled report on GitHub. Nothing is sent unless you submit it there, and GitHub
  issues are public. The report contains only the reported text, your reason, your note and the
  app version.
- **Files you export** (backups, Anki CSV, WAV audio) go only where you save them.

The developer receives none of this data. Shima Sanpo does not sell data or use it for
advertising.

## Deleting your data

- In the app: **More > Backup & restore > Reset this app**. This removes your progress, keys,
  consent choices and recordings. It first saves a safety backup of your progress on the phone;
  **Delete safety backups** on the same screen removes those too.
- Uninstalling the app removes everything it stored.
- Text already sent to an online provider is held under that provider's policy; contact the
  provider to delete it.

## Children

Shima Sanpo is not directed at children under 13, and its optional AI features are meant for
adults and teenagers.

## Changes

Changes to this policy are published on this page with a new effective date.

## Contact

Questions about privacy: open an issue at
<https://github.com/elgansayer/shima-sanpo/issues>.
