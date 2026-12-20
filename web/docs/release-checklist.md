# Renshuu Islands — background audio and learning progress

Release date: 8 December 2026.

## Delivered behavior

- Visibility changes no longer cancel ordinary listening. Background-sensitive pause timers use elapsed deadlines; speech/media failure watchdogs exclude hidden time.
- Prepared sessions contain real generated speech and intended gaps in one native WAV player. Media Session controls, native controls and WAV download are available. Japanese and English preparation is language-aware; unsupported device/local combinations fail explicitly.
- A requested screen wake lock is held only during active playback and released on hide or pause. It prevents automatic screen timeout when supported; it cannot prevent manual locking.
- Two-sentence sessions and daily goals count distinct sentences. Connected stories grow from two sentences to four and then a full passage. Translation is optional support, and listening never requires speaking.
- Known labels distinguish explicit user marks, correct unaided listening checks on separate days, and previous-version marks. Text exercises, replay and hinted answers do not establish checked listening knowledge.
- Easy sentences can be parked, restored, or included in familiar listening. N4 filtering and connected passages offer additional challenge.
- A Progress page shows daily activity, a seven-day chart, sentence history, speaking confidence, saved state, backups and story check-ins.
- Saves retain existing progress and resume position. Malformed original saved data is preserved for recovery rather than overwritten. Invalid imported backups leave current data intact. Credentials remain in memory and outside backups.
- Hiding the page ends active and pending microphone work; stale recognizer callbacks cannot erase the active recognizer reference.

## Validation

- 56 automated checks: 14 engine, 11 prepared audio, 13 progress model, 18 app integration.
- Browser checks on the managed preview: parking and labels; Progress page; two-sentence story and English support; story check-in after reload; optional kana hint; completed answer increases distinct daily count; saved state after navigation/reload.
- Narrow layout rendered in a 390px frame (375px document viewport after scrollbar). Progress document width was 375px with no horizontal page overflow. Its visible DOM contained no kanji. Kana reading size remained user-controlled.
- Native audio/provider behavior was tested with media and response fixtures. The preview environment has no installed Japanese device voice, and no live provider key was supplied.

## Remaining verification

- Physical Android/iOS screen locking and OS power-management behavior.
- Live provider synthesis using the user's own voice connection, including any provider-origin/CORS restrictions.
- Long-term learning outcomes and a screen-reader pass on the user's own phone.

No 100/100 learning-efficacy or universal background-playback claim is made. See learning-research.md for exact research coverage and sources. Progress is local to this browser/device; no automatic cloud synchronization was added.
