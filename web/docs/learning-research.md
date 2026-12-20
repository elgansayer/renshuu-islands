# Learning design and progress evidence

This note separates source claims, product decisions, and what was actually accessible during research.

## What the previous application meant by known

Before this update, a sentence entered the known-only playlist when its comprehension score reached **2 on a 0–3 scale**. Clicking “I understand this without English” immediately raised that score to at least 2. Two correct Practice answers could also reach it, including fill-blank and sentence-builder answers with visible text. No separate-day review or unaided listening evidence was required.

Speaking was separate: Missed reset the speaking score to 0; Hard used `max(1, previous − 1)`; Easy added 1 up to 3. Completed shadow-loop audio increased a listen counter, but did not itself increase comprehension. Activity stored unique sentence IDs per calendar day alongside action counts. Manual understood marks also incremented the old shadow activity count, so that count was not a pure measure of actual listening.

Progress was already saved in this browser's `localStorage`. Generated audio used IndexedDB. Full JSON export/import carried progress and custom content, but not API credentials, audio-cache blobs, or temporary microphone recordings. There was no cloud account or automatic cross-device progress synchronisation. Clearing browser data or changing origin could lose local progress without a backup.

## Useful ideas from Krashen

These are claims and proposals in Krashen's writings, not a claim that this app has demonstrated learning efficacy.

| Source | Relevant idea | Application decision |
| --- | --- | --- |
| [Principles and Practice in Second Language Acquisition](https://www.sdkrashen.com/content/books/principles_and_practice.pdf), 1982; internet edition 2009 | His input hypothesis prioritises understanding messages; his affective-filter hypothesis connects conditions such as anxiety with receptiveness to input. | Offer a meaning-first listening path with optional speaking and optional checking. Let the learner reveal support without losing points. |
| [Optimal Input](https://www.sdkrashen.com/content/articles/optimal_input_krashen_2020_.pdf), 2020 | Krashen describes useful input as comprehensible, compelling, linguistically rich, and abundant. It need not be understood word for word. He discusses stories and self-selected reading. | Make connected passages available, keep the topic interesting, and let the user select the difficulty. Understanding a story's message is a useful goal alongside detailed drills. |
| [The Case for Narrow Listening](https://www.sdkrashen.com/content/articles/the_case_for_narrow_listening.pdf), 1996 | He proposes repeated listening to brief recordings on personally interesting, familiar topics, gradually expanding the topic range. | Let users stay with an island and hear related passages instead of forcing random topic changes. A reusable familiar-topic playlist supports this. |
| [The Compelling (not just interesting) Input Hypothesis](https://www.sdkrashen.com/content/articles/the_compelling_(not_just_interesting)_input_hyothesis.pdf), 2011 | He argues that absorbing content can draw attention to the message and sustain engagement. | Topic choice and interesting small stories should take priority over a compulsory drill quota. |

The first, second, and fourth PDFs were readable through the research tools. The narrow-listening PDF itself returned no parsed lines, but indexed text from its opening pages was accessible.

**Do not mislabel the implementation.** `i+1` does not mean “exactly one unknown word.” The app cannot measure a learner's acquisition state precisely from clicks or a vocabulary percentage. Two successful checks on different days, review intervals, daily goals, and difficulty buttons are practical product rules. They are not thresholds prescribed by Krashen. Likewise, Krashen's emphasis on input should not be presented as proof that optional speaking practice is useless; the application retains the learner's speaking goals.

## Video inventory and access limits

The supplied blueprint names “Japanese in 3 Months”, a Hyperlingua walkthrough, listening guides, and AI workflows, but contains **no YouTube URLs, transcript, or exact historical watch-list**. The user subsequently supplied [the NaturalLanguageLearning videos page](https://m.youtube.com/@NaturalLanguageLearning/videos). Primary [channel metadata](https://www.youtube.com/channel/UCKIZRogrMpVeyqSU-tiaJVQ) identifies that handle as Mikel Hyperpolyglot. Opening the videos page returned only YouTube's footer; search-indexed creator pages supplied the useful catalog entries below.

This review searched across the channel's relevant themes: Japanese learning, listening progression, shadowing, recall, vocabulary retention, personal language islands, AI workflows, and material difficulty. It does not claim that every historical channel video was enumerated or watched. The original blueprint's exact historical watch-list remains unavailable.

| Creator video | Material accessible in this review | Original transcript export result |
| --- | --- | --- |
| [Can I learn Japanese in 3 months?](https://www.youtube.com/watch?v=FO9KtAU52Gw) | Indexed creator description and chapter list covering the experiment, sentence practice, listening, repetition, and goals. | No transcript available in this browser. |
| [How to Improve Listening Comprehension in a Foreign Language](https://www.youtube.com/watch?v=M7rbdeGu-tE) | Indexed chapter list: reading while listening, repetitions, comprehension versus speaking, passive review, and transition to native material. | No transcript available in this browser. |
| [How to Speak Any Language in 3 Months (My Complete System)](https://www.youtube.com/watch?v=wfUlga5VtRU) | Indexed creator chapter list plus a fully readable [third-party caption mirror](https://youtube2text.diguardia.org/v/how-to-speak-any-language-in-3-months-my-complete-system-wfUlga5VtRU), reviewed through the end. The mirror describes itself as public YouTube captions; it was not checked against playback or a directly retrieved original caption track. | No transcript available in this browser. |
| [Speak a Language in 7 Days (CHALLENGE)](https://www.youtube.com/watch?v=5tVjbbvfxqI) | A detailed indexed creator description: read with audio, hide the translation when comfortable, repeat/shadow, and optionally test recall. | Export deferred: `ad_playing`. |
| [Listen & Repeat for Speaking Fluency and Pronunciation (Hyperlingua Tutorial)](https://www.youtube.com/watch?v=BwKmp_2e2qE) | Indexed title, creator, and short description only; insufficient to extract additional detailed instructions. | Export deferred: `ad_playing`. |
| [Active Recall for Faster Language Speaking (Tutorial)](https://www.youtube.com/watch?v=k0Hm2l6Dxkw) | Indexed title, creator, and short description only. | Export deferred: `ad_playing`. |
| [Speak From Day 1 — Language Islands Tutorial](https://www.youtube.com/watch?v=6EB8hEaUBt8) | Indexed title, creator, and short description only. | Export deferred: `ad_playing`. |
| [ChatGPT prompts to learn to speak any language fast](https://www.youtube.com/watch?v=Q_N7Pqhl62c) | Indexed title, creator, and short description only. | Export deferred: `ad_playing`. |
| [How to Learn 1,000s of Words and Never Forget Them](https://www.youtube.com/watch?v=xZmF947uxFc) | Detailed indexed creator description and chapters about scheduled review, audio playlists, old sentences, native input, and active recall. The title's permanent-retention promise is not adopted. | No transcript available in this browser. |
| [I speak 12 languages — copy my 30 min learning routine](https://www.youtube.com/watch?v=_wYjXdt4a2I) | Indexed creator chapter list covering sentence lists, listening, shadowing, pronunciation checks, recall, advanced speaking, and progress. | Export deferred: `ad_playing`. |
| [This 45-Minute Routine Will Make You Fluent Fast](https://www.youtube.com/watch?v=zas7awYWp2k) | Indexed creator chapters covering vocabulary, listening, speaking, personal islands, and what it means to know a sentence. No specific mastery threshold is inferred from the chapter title. | No transcript available in this browser. |
| [How to Learn a Language From Zero to Fluent](https://www.youtube.com/watch?v=O01AD9NgqIQ) | Indexed original creator title and short promotional description only. | Export deferred: `ad_playing`. |
| [The 30,000-Sentence Method for Language Fluency](https://www.youtube.com/watch?v=IGqL05hJViw) | Indexed original creator title and short description only; catalogued, not a basis for prescribing a sentence quota. | Export deferred: `ad_playing`. |
| [Stop Memorizing Vocabulary. Do THIS Instead](https://www.youtube.com/watch?v=zESt2uNwIWw) | Indexed original creator title and short description only; no detailed recommendations inferred from the title. | No transcript available in this browser. |

Search-tool opens of several original pages initially failed. A subsequent browser pass successfully opened all **14 original video pages** and attempted the supported original-caption export on each. Six returned “No transcript is available for this YouTube video”; eight returned `ad_playing`. The visible player exposed unavailable captions, and the inspected ad state showed buffering at 0:00. No original transcript file was exported. There was no observed CAPTCHA or explicit denial of automated access; no authentication was attempted and no site control was bypassed. These are observed access limits in this browser, not a claim that the videos permanently lack captions.

**No video playback was watched or rewatched.** Coverage consists of seven original pages with useful indexed descriptions or chapter lists, seven with titles and short descriptions only, one complete third-party caption mirror read through the end, and the additional creator-published transcript below. It would be inaccurate to call this a full review of every video on the channel. Additional catalog leads about spaced repetition and immersion appeared on analytics sites without recoverable original video URLs; no detailed claims are attributed to those leads.

### Additional primary creator material

Mikel's own [post and embedded transcript about different repetition activities](https://www.linkedin.com/posts/mikel-telleria-mujika-914137115_how-to-apply-dr-andrew-hubermans-neuroplasticity-activity-7167800879612346369-W-AB) was accessible in full. It distinguishes reading with or without translation, audio with text, reading aloud, listening followed by repetition, and simultaneous shadowing. The app can expose those choices without adopting his neuroscience explanation, comparative-efficiency claims, or rapid-fluency guarantees.

The complete-system caption mirror describes preparing connected personal paragraphs, changing one component of a familiar sentence, and turning corrected conversation material into further practice. Its broad topics match the original video's indexed chapters. These are useful design candidates; the mirror is secondary access to the speaker's words, not independent validation of the method.

Krashen and Mikel make different claims about the role of output. The app should offer both comprehensible input and optional production practice rather than presenting them as one unanimously supported theory.

### Insight to implementation mapping

| Insight or source | Status in this update |
| --- | --- |
| Understanding and production should be visible separately; supported by the listening guide's explicit distinction | Implemented in source: transparent listening evidence labels and separate Recall self-ratings. The exact two-day threshold is our heuristic. |
| Personal choice and comprehensible messages; Krashen's optimal/compelling input writings | Implemented in source: “Just listen for meaning”, optional output, optional English support, and topic choice. |
| Connected personal paragraphs; complete-system chapters and caption mirror | Implemented in source: connected stories in two-sentence, four-sentence, and whole-story steps. More generated personal stories remain a future extension. |
| Move on and revisit old material; listening guide and vocabulary-retention video descriptions | Implemented in source: N4 selection, parking easy material, restoration, due-review selection, and a familiar listening playlist. Review dates are product heuristics. |
| Distinguish a small routine from acquisition claims | Implemented in source: a two-sentence practice goal, distinct-sentence counts, activity history, and exposure counts without automatic mastery. |
| Keep progress available | Implemented in source: migration, browser-local saves, resume state, validated backups, and a save-status dashboard. This remains local persistence, not automatic cloud synchronisation. |
| Separate repeat-after from simultaneous shadowing; creator's primary transcript | Implemented in source: input-only playback and a zero-gap shadow-together option, alongside the existing repeat-after pauses. The app does not claim to detect whether the learner actually spoke. |
| Create relevant practice; personal-island chapters and complete-system caption mirror | Existing AI island/coach tools support custom content; generation has a difficulty choice and a topic-related prompt. Stronger connected-paragraph generation and correction-follow-up selection remain optional extensions requiring a provider connection. |

“Implemented in source” records inspected code, not a claim that every browser or external voice provider has been verified. Integration and device checks are reported separately.

## Prioritised product decisions

### 1. Make every known label explainable

The new `RIProgress` module distinguishes:

- **New:** no recorded practice.
- **Learning:** some exposure or checks, without the known criteria below.
- **Known · you marked:** an explicit learner assessment; not an independent check.
- **Known · checked:** correct listening checks without a kana hint on at least two distinct calendar days. Same-day repetitions do not satisfy this rule.
- **Known · previous progress:** preserved legacy comprehension of at least 2, honestly labelled rather than retroactively treated as new evidence.

Reading, fill-blank, builder, hinted checks, and passive replay never establish checked listening knowledge. Speaking days record unaided, self-rated recall separately; they are not pronunciation assessments. A failed unaided listening check clears the checked evidence and old inferred legacy status, while preserving an explicit self-mark. “Needs practice” or “Learning” clears all known flags.

### 2. Make small progress visible

Provide a configurable daily goal starting at **two distinct sentences**, a visible `0 / 2 → 1 / 2 → 2 / 2` count, recent activity, and a resumable session. This counts practice, not two newly acquired sentences. Replaying the same sentence many times must not inflate the distinct-sentence goal. Display completed listens and check attempts separately.

Also support two-sentence chunks of a connected story: hear the whole thought, reveal support if needed, and continue to the next connected thought. A daily goal and a longer passage solve different needs.

### 3. Let the learner move past easy material

“Too easy” explicitly self-marks and parks a sentence from active study while retaining it for familiar listening and restoration. “Needs practice” clears known status and makes the sentence due. Let the learner select N4 material or connected passages without completing every elementary sentence first. Difficulty should stay under the user's control.

The simple review schedule is deliberately transparent: first successful checks return in one day; known sentences return in seven days; a miss is due today. Parked items are not due. These intervals are a starting heuristic, not an optimised spaced-repetition model.

### 4. Preserve evidence and show save limits

Keep backwards-compatible migration, save after meaningful changes, restore the previous position, and include progress records in validated JSON backups. Show the save state and last-backup time. Do not call browser-local storage cloud sync. Resume state must be validated by the UI, and question options should be reconstructed rather than trusted from imported data.

## Implementation evaluation

Use observable acceptance checks rather than increasing a subjective score until it says 100:

- Old progress remains available and is labelled as old evidence.
- A visible-text or hinted answer cannot become checked listening knowledge.
- Repeated same-day correct answers do not bypass the separate-day rule.
- Correct, wrong, and self-marked cases produce the documented status and due date.
- Two distinct practised sentences meet a two-sentence goal; duplicate repetitions do not.
- Easy items can be parked and restored without deleting their history.
- Reload and validated backup round-trips preserve progress and resume position.
- Invalid dates, duplicate IDs, nonfinite counters, and prototype keys cannot corrupt the data model.
- Connected passage controls preserve kana-only visible content and accessible text size.
- Unsupported browser/audio/provider behaviour is reported honestly.

Passing a defined implementation checklist supports a completion claim for that checklist. It does not establish 100% language-learning efficacy, perfect Japanese proficiency, or compatibility with every browser and provider.
