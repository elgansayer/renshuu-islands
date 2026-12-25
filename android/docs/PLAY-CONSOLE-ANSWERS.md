# Play Console answers

Answers to paste into the Play Console for Shima Sanpo, drawn from an audit of the code on
20 December 2026. Re-check them whenever a network call, permission or SDK changes.

## App content

| Section | Answer |
|---|---|
| Privacy policy | <https://elgansayer.github.io/shima-sanpo/privacy/> |
| App access | All functionality is available without special access. No login. The optional online voices and AI features need the reviewer's own API key; they are off by default. |
| Ads | No, the app contains no ads. |
| Content rating | See below. |
| Target audience | 13–15, 16–17 and 18 and over. Not designed for children; not in Designed for Families. |
| News app | No. |
| Health, financial, government, COVID-19 | No. |
| Data safety | See below. |
| Foreground service | See below. |

## Data safety

The developer receives no data: there is no account, analytics, crash reporting, ads SDK or
developer server. Data leaves the phone only when the learner turns on an optional feature,
agrees to its terms, and uses it. Because the app itself transmits that data off the device, it
is declared conservatively as collected.

**Does your app collect or share any of the required user data types?** Yes.

| Data type | Collected | Shared | Ephemeral | Required | Purpose |
|---|---|---|---|---|---|
| App activity > Other user-generated content (lines played through an online voice; topics, transcripts, coach turns and words sent to the AI helper) | Yes | No | No | Optional | App functionality |
| Audio > Voice or sound recordings (only when the phone has no on-device recogniser and the learner agrees to its online one) | Yes | No | No | Optional | App functionality |

"Shared: No" relies on Google's exemption for transfers the user starts and expects: each
transfer goes to the provider the learner chose, with their own key, after they agreed in the
app. If a reviewer disagrees, mark the same two rows as shared for App functionality.

Not collected: location, personal info, financial info, contacts, photos, files, calendar,
messages, health, web history, device IDs, app info and performance. API keys are credentials
stored encrypted on the device and sent only to their own provider.

**Security practices**

- Data is encrypted in transit: yes. Cloud endpoints must be HTTPS; cleartext is allowed only to
  the phone's own loopback address for local voice servers.
- Users can request deletion: left blank (the question is optional), because the developer cannot
  delete text already sent to an online provider. On the phone: Settings > Backup & restore > Reset this app, then Delete safety
  backups; or uninstall.
- Independent security review: no.

Evidence: `core/providers/Http.kt`, `core/providers/ProviderModels.kt`, `core/ai/GeminiText.kt`,
`core/ai/AiConsent.kt`, `app/ai/JapaneseRecognizer.kt`, `app/data/SecretStore.kt`,
`res/xml/network_security_config.xml`, `res/xml/data_extraction_rules.xml`.

## Content rating (IARC questionnaire)

Submitted on 25 December 2026. Category: **All other app types**. Result: Everyone (ESRB),
PEGI 3, all ages (ClassInd).

| Question | Answer |
|---|---|
| Ratings-relevant content in the app package | No |
| Users interact or exchange content with each other | No |
| Content that isn't part of the initial download | Yes: the question names AI-generated content, and the app has optional text generation with the learner's own Gemini key |
| That content can include violence, sexual material, offensive language or drugs | No: the system instruction forbids the harmful categories, and every output has a report button |
| Promotes or sells age-restricted products | No |
| Shares precise location with other users | No |
| Digital purchases | No |
| Cash rewards, gift cards, crypto or NFTs | No |
| Web browser or search engine | No (only the privacy policy and AI report pages open, in a browser tab) |
| Primarily a news or educational product | Yes |

Submit the questionnaire again if an update changes any of these answers.

## Foreground service declaration

Saved on 25 December 2026. The console asked only for a task and a video link per type:

| Type | Task ticked | Video (unlisted) |
|---|---|---|
| Data sync | Network processing: Other ("uploading or downloading") | <https://www.youtube.com/watch?v=wTv2ZuVypR0> |
| Media playback | Media playback | <https://www.youtube.com/watch?v=PNxzal3rTmg> |

Keep both videos online: reviewers may open them on any update. The descriptions below are for
forms or reviewer questions that ask for text.

Type: `mediaPlayback` (`FOREGROUND_SERVICE_MEDIA_PLAYBACK`).

Description to paste:

> Shima Sanpo plays a continuous listening lesson that the user starts by pressing Play: a
> Japanese sentence, its English meaning, then a timed pause for the user to answer aloud. The
> lesson is designed to be heard with the phone locked while walking, so playback must keep
> running when the app is in the background. The service runs only while a lesson is playing or
> paused, shows a media notification, and is controlled from the notification, the lock screen
> and headset buttons. Stopping it early would cut off the lesson the user asked for.

Video: record about 30 seconds that show pressing Play in the app, locking the screen, the lesson
continuing (lock-screen media controls and audio), then pausing from the lock screen. Upload it
unlisted to YouTube and paste the link.

Second type: `dataSync` (`FOREGROUND_SERVICE_DATA_SYNC`), for **Offline downloads**.

Description to paste:

> Shima Sanpo lets the user download the spoken audio of whole course levels for offline use.
> The user opens Settings > Offline downloads, ticks the levels they want and presses Download.
> Each level is thousands of short audio clips, made with the user's chosen voice and saved in
> the app's own storage, which takes from minutes to hours. The download must keep going when
> the user leaves the app or locks the phone, so it runs in a foreground service with a progress
> notification and a Cancel button. The service stops as soon as the download finishes, fails or
> is cancelled. It never starts on its own.

Video: record about 30 seconds that show Settings > Offline downloads, ticking N5, pressing
Download, the progress notification with its Cancel button, then locking the phone and unlocking
it to show the count has moved on. Upload it unlisted to YouTube and paste the link.

## Store listing AI labels

The icon and feature graphic are labelled as made with AI. The phone screenshots are real app
captures and are not labelled.

## AI-generated content

Every AI output has an in-app **Report** button: each Coach suggestion and reply, each memory hook
(Lab and Vocabulary), each Lab question, a newly generated island (Lab) and **Report AI content** in a personal island's menu. The
item is hidden or removed on the phone at once, and a prefilled report opens on GitHub with the
label `ai-report`. The system instruction forbids sexual, hateful, harassing, violent, self-harm
and dangerous content (`core/ai/AiPrompts.kt`). Review `ai-report` issues to tighten that
instruction.
