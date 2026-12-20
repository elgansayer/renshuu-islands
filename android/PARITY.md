# Shima Sanpo: website to Android parity table

This table compares the reference website (`web/src/*.js`, `web/src/page.html`, `web/tests/*.test.mjs`) with the native Android port (`android/core`, `android/app`). It lists every screen, setting, action, persisted field and web test case that was inventoried, the native file that replaces it, the native test that covers the same rule, and a result.

Course levels N5 to N2 are practice bands for this course. Nothing here claims equivalence with any official JLPT result.

How this was built: web items were collected by grep of the sources named in the Web source column. Native destinations were found by grep of the Android tree. The Native test column maps by test name and rule. Assertions inside each native test were not all read, so a mapping marked "closest" means the names and rules line up but the exact assertions were not compared.

## Legend

- Kind: screen, setting, action, field, test.
- Web source is `path:line` under `web/src` (or `web/tests`).
- Native destination is a path under `android/core/src/main/kotlin/com/elgansayer/shimasanpo/core` (shown as `core/...`) or `android/app/src/main/java/com/elgansayer/shimasanpo` (shown as `app/...`).
- Native test is a path under `core/src/test`, `app/src/test` or `app/src/androidTest` (shown as `core-test/...`, `app-test/...`, `android-test/...`).
- Result: `pass` means every native test named in that row was found in the JUnit XML results of the final run and passed. `pass (whole suite)` means the row names a test class but no single test, and every test in that class passed. Results come from `core/build/test-results/test`, `app/build/test-results/testDebugUnitTest` and the instrumented XML for both emulators in `evidence/connected-emulator-*/`. `tools/parity-check.py` checks them against the names in this table. Rows that name a device script (`tools/web-roundtrip/run.sh`, `tools/media-keys.sh`, `tools/device-soak.sh`) are checked against that script's saved evidence in `evidence/`, which must have no FAIL line. After the island pack change it confirmed all 249 `pass` rows: 195 by named tests, 51 by whole suites and 3 by device-script evidence. A pass shows the native test passed. It does not show that the test asserts everything the web item does (see "closest" above). `MISSING` means no native feature was found by grep. `N/A` means a web-only concern. `MISSING (no native test)` means the feature exists but no matching native test was found.
- `IMPROVED:` marks an intentional native improvement.
- Shorts-review branch (`feat/shorts-review-gaps`, 20 December 2026): core 278 tests, app unit 4, lint with no issues, and the 14 instrumented tests on API 26 all passed. The instrumented tests were not rerun on API 37, and the device scripts were not rerun. The `evidence/` files still come from the final run below.
- Final run (20 December 2026, see `docs/TEST-RESULTS.md`): core 254 tests, app unit 4, instrumented 14 on API 37 and 14 on API 26, then 15 on API 37 after the voice setup change (`evidence/connected-emulator-5554-provider-setup/`). After the island pack change (TEST-RESULTS section 9b): core 286 tests, app unit 4, instrumented 15 on API 26, website round trip 30/30 device checks and 7/7 website checks on API 26. All passed, with 0 failures and 0 errors. Lint found no issues. Device scripts on the same build: website round trip 25/25 device checks (including the next-day reopen) and 7/7 website checks on each emulator, media keys 7/7 on each, and a 60-minute screen-off soak on API 37 with 3/3 checks and 13/13 samples asleep and playing (12 in Doze deep idle, 1 in a Doze maintenance window).

## 1. First run and voices

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| Onboarding and voice setup | screen | app.js:632 (`settingsDrawer`), engine.js | app/ui/screens/VoicesScreen.kt (`VoicesScreen(onboarding=true)`), app/data/NativePrefs.kt (`onboarding_done`) | android-test/AppUiTest.kt `onboardingThenIslandsThenIsland` | pass |
| Voices (Japanese and English device voices) | screen | app.js:632, app.js:633 | app/ui/screens/VoicesScreen.kt, app/tts/DeviceSpeechRenderer.kt. IMPROVED: per-language voice rules (`ja_engine`, `ja_voice`, `en_engine`, `en_voice`) and an offline bilingual sample | core-test/providers/ProviderRoutingTest.kt | pass (whole suite) |
| `load-speakers` | action | app.js:633 | app/tts/providers/ProvidersScreen.kt (local server speaker list), core/providers/LocalVoiceServer.kt | core-test/providers/LocalVoiceServerTest.kt `speakersAreListedPerStyle` | pass |
| `test-voice` | action | app.js:632 | app/ui/screens/VoicesScreen.kt (bilingual sample) | android-test/AppUiTest.kt `onboardingThenIslandsThenIsland` (asserts the bilingual sample control is shown; closest) | pass |
| `test-english` | action | app.js:632 | app/ui/screens/VoicesScreen.kt (English sample) | none found | MISSING (no native test) |
| `stop-audio` | action | app.js:632 | app/playback/LessonCoordinator.kt, app/playback/PlaybackService.kt | core-test/playback/LessonEngineTest.kt `stopKeepsPlaceAndPlayRebuilds` | pass |
| `settings` (open settings) | action | app.js:385 | app/ui/screens/MoreSettings.kt `SettingsScreen` | android-test/AppUiTest.kt `everyMoreDestinationOpensAndReturns` | pass |
| `close-overlay` | action | app.js:626 | Compose back navigation (app/ui/AppRoot.kt) | none | N/A (web-only overlay; native uses navigation) |
| `protect-storage` | action | app.js:533 | none | none | N/A (web-only: `navigator.storage.persist`; native uses app-private Room database, app/data/UserDatabase.kt) |
| `clear-cache` | action | app.js:632 | app/tts/ClipCache.kt, `cache_cap_mb` in app/data/NativePrefs.kt | none found | MISSING (no native test) |
| `precache` | action | app.js:632 | app/playback/LessonPlayer.kt (renders ahead per session; never the whole course). IMPROVED: Settings > Offline downloads renders and keeps whole levels on request (app/offline/, core/offline/) | core-test/playback/LessonEngineTest.kt `neverRendersTheWholeCourseAhead`, core-test/offline/OfflineCatalogTest.kt, OfflineDownloaderTest.kt | pass |
| Provider `browser` (browser speech) | setting | app.js:10 | Device speech: app/tts/DeviceSpeechRenderer.kt | core-test/providers/ProviderRoutingTest.kt `deviceVoiceUnlessChosenAndConsented` | pass |
| `browserVoiceURI` | setting | app.js:10 | per-language device voice choice (`ja_voice`, `en_voice`) in app/data/NativePrefs.kt | core-test/backup/BackupTest.kt `webVoiceToMap` handling (closest: `settingsClampAndRejectUnsafeStrings`) | N/A (web-only: browser voice URI) |

## 2. Islands and guided practice

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| Islands hub (map of islands, search, track filter) | screen | app.js:595 `islandsView`, app.js:596 `hubCards`, app.js:597 `hubResults` | app/ui/screens/IslandsScreen.kt `IslandsScreen`, `IslandRow` | android-test/AppUiTest.kt `onboardingThenIslandsThenIsland` | pass |
| Island picker popover | screen | app.js:606-624 `pickerCurrent`, `pickerResults`, `islandPopover` | app/ui/screens/IslandsScreen.kt | none found | MISSING (no native test) |
| Island page: Lines tab (web tab `shadow`) | screen | app.js:535 `shadow` | app/ui/screens/IslandScreen.kt `LinesTab` | core-test/lesson/LessonRulesTest.kt `jumpShowsAllLinesAndOpensTheLine` (closest) | pass |
| Island page: Listen and repeat tab | screen | app.js:535-536 `shadowLoop` | app/ui/lesson/StudyTab.kt `StudyTab` (the Study tab is the web `shadow` view; the separate native `ListenTab` no longer exists), core/lesson/LessonRules.kt | core-test/lesson/LessonRulesTest.kt `shadowLoopEndOfIslandAndSessionSize`, `inputOnlyStudyLoopHearsTwoSentencesOnceEachThenStops` | pass |
| Island page: Recall tab (web tab `recall`) | screen | app.js:537-541 `recallDeck`, `recall`, `revealRecall`, `gradeRecall` | app/ui/screens/IslandScreen.kt `RecallTab`, core/session/Study.kt `gradeRecall` | core-test/session/SessionRulesTest.kt `recall grades follow gradeRecall` | pass |
| Island page: Practice tab (web tab `practice`) | screen | app.js:543-557 `startPractice`, `practice`, `answerPractice` | app/ui/screens/IslandScreen.kt `PracticePanel`, core/session/Study.kt | core-test/session/SessionRulesTest.kt `practice answers adjust comprehension and record a check` | pass |
| Island page: Patterns tab (web tab `patterns`, matrix and verb tables) | screen | app.js:574-578 `patterns`, `patternCard`, `playPatterns` | app/ui/lesson/PatternsTab.kt `PatternsTab` (matrix, verb tables, six-step escalator, recall mask, "Shadow this set"), core/lesson/Patterns.kt | core-test/lesson/PatternsTest.kt `bookMatchesTheWebData`, `patternSetsAndLabels`, `recallMask` | pass |
| Story / monologue view (`story-english`, `story-span`, `story-followed`, `monologue`) | screen | app.js:569-572 `storyLines`, `storyView` | app/ui/lesson/PatternsTab.kt (`PatternMode.MONOLOGUES`, span 2/4/whole, English toggle), core/lesson/Patterns.kt (`followed`, `listenedWhole`; `storyProgress` saved) | core-test/lesson/PatternsTest.kt `storyProgressMatchesTheWebShapeAndRoundTrips`, `twoStoryFollowedSurvivesSaveAndLoadWithoutKnownProof` | pass |
| Course journey: map, unit lesson, quiz, retell, kana guide (placement and checkpoint) | screen | journey.js:351 `view`, journey.js:352 (`kana`, `lesson`, `quiz`, `retell`), app.js:409 `courseStudy` | app/ui/course/CourseScreen.kt (route `course`), CourseMap.kt, CourseLesson.kt, CourseQuiz.kt, CourseRecorder.kt, CourseAtlasUi.kt; core/course/Journey.kt, CourseBook.kt, CourseState.kt, ReadingGuide.kt, CourseAtlas.kt | core-test/course/JourneyTest.kt `placement and checkpoint questions gate listening and results reload (app_test 472)`, `kana guide and writing preference persist (app_test 527)` | pass |
| Island lesson stage picker (Study, Listen, Known only) | screen | app.js:467 `stagePicker`, `ui.stage` | app/ui/lesson/StudyTab.kt `StagePicker` (Study, Listen, Known only), core/lesson/LessonRules.kt `setStage` | core-test/lesson/LessonRulesTest.kt `stageLabelsAndEnglishVisibility`, `needsSupportReturnsToTheStudyStage` | pass |
| Hub `hub`, `hub-more`, `island-picker` | action | app.js:589, 592, 604 | app/ui/screens/IslandsScreen.kt, app/ui/screens/StudyScreen.kt `StudyScreen`, app/ui/screens/MoreSettings.kt `SettingsScreen` | android-test/AppUiTest.kt | pass (whole suite) |
| `choose-island` | action | journey.js:241 | app/ui/screens/IslandsScreen.kt (`openIsland`) | android-test/AppUiTest.kt | pass (whole suite) |
| `tab` | action | app.js:465 | Compose navigation bar (app/ui/AppRoot.kt) | android-test/AppUiTest.kt `reselectingIslandsTabReturnsToTheMap` (tapping the open tab returns to its first screen) | pass |
| `jump` | action | app.js:465 | app/ui/screens/IslandScreen.kt `jumpTo` (line list opens the line in the Study tab) | core-test/lesson/LessonRulesTest.kt `jumpShowsAllLinesAndOpensTheLine` | pass |
| `word` | action | app.js:463 | app/ui/words/WordsUi.kt | core-test/words/VocabularyTest.kt | pass (whole suite) |
| `token-english` | action | app.js:463 | app/ui/words/WordsUi.kt | none found | MISSING (no native test) |
| `replay` | action | app.js:468 | app/ui/screens/IslandScreen.kt | none found | MISSING (no native test) |
| `favorite` | action | app.js:462 | app/ui/Edits.kt, app/data/StateRepository.kt | core-test/backup/BackupTest.kt `roundTripIsIdempotent` (closest) | pass |
| `difficulty` | action | app.js:499 | app/ui/screens/IslandScreen.kt, core/progress/Progress.kt (`easy`/`hard`) | core-test/backup/ProgressTest.kt `parkingAndDue` | pass |
| `next`, `prev`, `peek`, `understood` | action | app.js:535 | app/ui/lesson/StudyTab.kt, core/lesson/LessonRules.kt | core-test/lesson/LessonRulesTest.kt `nextAndPreviousWrap`, `understoodMarksKnownWithoutDailyCreditAndLearningClearsIt`, `stageLabelsAndEnglishVisibility` | pass |
| `hint`, `reveal`, `grade`, `recall-mode`, `recall-replay`, `recall-restart` | action | app.js:539 | app/ui/screens/IslandScreen.kt `RecallTab`, core/session/Study.kt | core-test/session/SessionRulesTest.kt (grades) | pass (whole suite) |
| `practice-mode`, `practice-audio`, `practice-hint`, `practice-next`, `practice-restart`, `practice-review`, `answer` | action | app.js:554 | app/ui/screens/IslandScreen.kt `PracticePanel` | core-test/session/SessionRulesTest.kt (questions and answers) | pass (whole suite) |
| `tile`, `remove-tile`, `builder-check`, `builder-clear`, `builder-undo` | action | app.js:554 | core/session/Study.kt `builderCorrect`, app/ui/screens/IslandScreen.kt | core-test/session/SessionRulesTest.kt (closest) | pass (whole suite) |
| `mask`, `unmask`, `step`, `verb`, `pattern-tab`, `pattern-audio`, `pattern-english` | action | app.js:572-576 | app/ui/lesson/PatternsTab.kt (`PatternsUi`: verb, mask, unmasked, step, monologue, span, english), core/lesson/Patterns.kt | core-test/lesson/PatternsTest.kt `recallMask`, `patternSetsAndLabels`, `storyProgressMatchesTheWebShapeAndRoundTrips` | pass |
| `focus` | action | app.js:604 | app/ui/screens/IslandScreen.kt (`focus` state, "Enter focus mode" button, Back leaves focus first, `onFocusChange` hides app chrome) | none found | MISSING (no native test) |
| `short-listening-check`, `two-story`, `search-sentence` | action | app.js:533 | `search-sentence`: app/ui/screens/IslandsScreen.kt. `two-story` and `short-listening-check`: app/ui/screens/IslandScreen.kt `entry` parameter, PatternsTab.kt `twoStory`. Listening checks: core/progress/Progress.kt | core-test/backup/ProgressTest.kt `unaidedListeningOnTwoDaysIsCheckedKnown`, core-test/lesson/PatternsTest.kt `twoStoryFollowedSurvivesSaveAndLoadWithoutKnownProof` | pass |
| `listen-english`, `hear-english` | action | app.js:102, app.js:103 | app/playback/LessonPlayer.kt (English clips in the planner) | core-test/walk/PlayerCasesTest.kt | pass (whole suite) |
| `stage` | action | app.js:467 | app/ui/lesson/StudyTab.kt `StagePicker` (session stage; saved to `settings.listeningStage` through `LessonRules.setStage`) | core-test/lesson/LessonRulesTest.kt `stageLabelsAndEnglishVisibility` | pass |
| `mic-check`, `studio-record`, `record`, `my-voice` | action | app.js:539, 603, journey.js:248 | `mic-check`: app/ui/ai/SpeakingCheck.kt in the Recall tab (app/ui/screens/IslandScreen.kt:370), app/ui/ai/SpeechCapture.kt `CaptureMode.MIC_CHECK`, app/ai/JapaneseRecognizer.kt, core/ai/SpeechRules.kt. `studio-record`: app/ui/ai/CoachScreen.kt "Record & transcribe" (`CaptureMode.TRANSCRIBE`). `record`: app/ui/screens/RecordPanel.kt and app/ui/course/CourseRecorder.kt `RetellRecorder` (course retell); `my-voice`: course retell playback. IMPROVED: the on-device recogniser is preferred and an online one needs consent | core-test/ai/SpeechRulesTest.kt `heardTextMatchesTheSpeechTextOrTheKana`, `onDeviceIsPreferredAndOnlineNeedsConsent`, `recogniserErrorsMapToPlainWording`. None found for `record` and `my-voice` | `mic-check`, `studio-record`: pass. `record` and `my-voice`: MISSING (no native test) |
| `prime-transcript`, `clear-transcript` | action | app.js:602 | app/ui/ai/LabScreen.kt `TranscriptPanel`, app/ui/ai/AiSession.kt `primeTranscript`, `clearTranscript`; core/ai/AiPrompts.kt | core-test/ai/GeminiTextTest.kt `generatedIslandIsValidated`, core-test/ai/AiIslandsTest.kt `generatedIslandSurvivesTheNormaliserUnchanged` | pass |
| Personal island builder | screen | builder.js, app.js:80 `openBuilder`, app.js:657 `addManual` | app/ui/screens/BuilderScreen.kt, core/builder/IslandBuilder.kt | core-test/builder/IslandBuilderTest.kt; android-test/ProductFlowTest.kt `builderCreatesAPersonalIslandFromTheScreen` | pass (whole suite) |
| `open-modal` (manual form) | action | app.js:596 | app/ui/screens/BuilderScreen.kt | core-test/builder/IslandBuilderTest.kt `web test - validates all lines before saving` | pass |
| `export-anki` | action | app.js:664 `exportAnki`, pack.js `anki` | core/interop/IslandPack.kt `anki`; app/ui/screens/IslandScreen.kt "Export for Anki"; app/ui/screens/BackupScreen.kt "My islands for Anki". Replaces the Anki CSV | core-test/interop/IslandPackTest.kt `each example pack gives exactly its Anki conformance file`, `a KanaPanel line exported again from here keeps the same Anki note`, `the same GUID is written once`; device script `tools/web-roundtrip/run.sh`: the app's Anki file is identical to the website's for the same island apart from the app name in the deck | pass |
| `export-pack`, `export-my-islands` | action | app.js:663 `islandPack`, app.js:665 `exportPack`, pack.js `fromIslands` | core/interop/IslandPack.kt `fromIslands`, `encode`; app/ui/screens/IslandScreen.kt "Export island pack"; app/ui/screens/BackupScreen.kt "Export my islands" | core-test/interop/IslandPackTest.kt `a personal island survives the trip out and back exactly`, `a course island exports with its glosses and comes back as a renamed personal copy`; device script `tools/web-roundtrip/run.sh`: the app's pack is the website's JSON apart from exportedAt and app name | pass |
| `import-pack` | action | app.js:667 `importPack`, pack.js `parse`, `merge` | core/interop/IslandPack.kt `parse`, `merge`; app/data/BackupManager.kt `readPack`; app/ui/screens/BackupScreen.kt "Import an island pack" | core-test/interop/IslandPackTest.kt `files that are not usable version 1 Japanese packs are refused whole`, `KanaPanel lines become personal islands that keep their origin, and re-import updates in place`, `an import never removes the learner's own lines from a matching island`, `backups keep a line's origin and context`; device script `tools/web-roundtrip/run.sh`: the spec's KanaPanel example imports as 2 islands, 3 sentences, 1 skipped | pass |
| Vocabulary page (`vocab-*`: `play`, `english`, `reveal`, `known`, `miss`, `jump`, `next`, `prev`) | action | app.js:601 `vocabView` | app/ui/words/DictionaryScreen.kt, core/words/Vocabulary.kt | core-test/words/VocabularyTest.kt | pass (whole suite) |
| Lab view (`ai-mnemonic`, `save-mnemonic`, `topic-example`) | screen/action | app.js:602 `labView`, app.js:601, app.js:634 | app/ui/ai/LabScreen.kt (route `lab`: transcript island, topic form with examples, sound hooks), app/ui/ai/AiSession.kt, core/ai/AiIslands.kt, GeminiText.kt. IMPROVED: a versioned consent record gates every AI request (core/ai/AiConsent.kt) and the key never enters backups; no equivalent consent record was seen in the web sources read | core-test/ai/AiIslandsTest.kt `mnemonicsSurviveTheNormaliser`, `mnemonicWithKanjiIsRefusedInsteadOfSilentlyDropped`; core-test/ai/GeminiTextTest.kt `mnemonicMustBeVisibleText`; core-test/ai/AiConsentTest.kt `onlyAGrantedRecordForTheCurrentWordingCounts`; android-test/AiFlowTest.kt `labTopicBecomesASavedIsland` | pass |
| Coach view (`coach-mode`, `coach-add`, `coach-audio`, `coach-review`, `send-chat`, `end-chat`, `chat-play`, `course-stop`) | screen/action | app.js:603 `coachView`, app.js:655-660 `withAI`, `addGenerated`, `sendChat`, `reviewCoach` | app/ui/ai/CoachScreen.kt (route `coach`: one-minute speak and conversation, review, add to my island, listen), app/ui/ai/AiSession.kt, core/ai/GeminiText.kt, AiIslands.kt (`coachAdd`) | core-test/ai/AiIslandsTest.kt `coachAddPortsAddManual`, `coachAddWithoutParticleBlanksTheLastWordAndSpeaksWaAndO`; core-test/ai/GeminiTextTest.kt `chatReplyIsValidated`, `coachCorrectionsAreValidated`, `chatHistoryKeepsTheLastTwentyTurnsWithSafeRoles`; android-test/AiFlowTest.kt `coachFeedbackCanBeAddedToTheIsland` | pass |

## 3. Screen-off playback and transport

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| Player (walk) screen | screen | app.js:350 `walkView`, walk.js | app/ui/screens/PlayerScreen.kt | app-test/PlayerContractTest.kt `playerViewSurvivesTheSessionExtrasBundle` | pass (XML seen: 4 tests, 0 failures) |
| Background audio panel and prepared track | screen | app.js:500 `backgroundPanel`, background.js | app/playback/PlaybackService.kt (Media3 MediaSessionService), app/playback/LessonPlayer.kt, app/playback/ExoAudioSink.kt. IMPROVED: speech and silence share one Media3 timeline, and there is no 30-line or 15-minute screen-off limit | android-test/PlaybackJourneyTest.kt `guidedBilingualAcrossIslandsWithScreenOffPauseAndResume` | pass |
| `prepare-background` | action | app.js:500, app.js:509 `prepareBackground` | app/playback/LessonCoordinator.kt (rolling render window) | core-test/playback/LessonEngineTest.kt `neverRendersTheWholeCourseAhead` | pass |
| `background-play`, `background-pause` | action | app.js:500 | app/ui/screens/PlayerScreen.kt `Transport`, PlaybackService | core-test/playback/LessonEngineTest.kt `pauseInAnswerGapResumesTheRemainderOfTheSameExercise` | pass |
| `background-download` | action | app.js:500 | app/offline/OfflineDownloadService.kt (whole levels, not per track) | core-test/offline/OfflineDownloaderTest.kt | IMPROVED (web: offline WAV download for a browser audio element; native downloads levels of clips in a foreground service and plays them from the Media3 timeline) |
| `background-cancel` | action | app.js:500 | app/playback/LessonCoordinator.kt (cancel render) | core-test/playback/LessonEngineTest.kt `staleSynthesisAfterNavigationIsDiscarded` | pass |
| `walk-toggle`, `walk-start`, `walk-resume`, `walk-island`, `walk-*` | action | app.js:122, 171, 173, 186-187, 354 | app/ui/screens/PlayerScreen.kt, core/session/WalkActions.kt | core-test/session/SessionRulesTest.kt (`walk credit`, `walk point`) | pass |
| `shadow-start`, `handsfree-start`, `pattern-play` | action | app.js:65 | `shadow-start` and `handsfree-start`: Repeat, Shadow and Recall routines in app/ui/screens/PlayerScreen.kt `RoutineEditor`. `pattern-play`: app/ui/lesson/PatternsTab.kt `play()` ("Shadow this set"), app/ui/lesson/LessonRunner.kt | core-test/walk/PlayerCasesTest.kt; core-test/lesson/PatternsTest.kt `patternSetsAndLabels` (pattern set only) | pass |
| `keepScreenOn` | setting | app.js:10, app.js:523-524 `releaseWakeLock`, `syncWakeLock` | foreground Media3 media service (app/playback/PlaybackService.kt) | none | N/A (web-only wake lock; replaced by a foreground media service) |
| Wake lock message and request | field | app.js:14 (`wakeLock`, `wakeRequest`, `wakeMessage`) | none | none | N/A (web-only) |
| Walk settings fields: `gap`, `answer`, `order`, `listenCount`, `mode`, `scope`, `mix`, `announce`, `meaning`, `bilingual`, `englishOnly`, `playerVersion`, `id`, `done` | setting | walk.js:17-30 | core/walk/WalkSettings.kt `WalkSettings` | core-test/walk/WalkSettingsTest.kt `validValuesKept` | pass |
| Walk modes `listen`, `repeat`, `shadow`, `recall` | setting | walk.js:21, 69-95 | core/walk/WalkSettings.kt `WalkMode`, core/walk/ClipPlanner.kt | core-test/walk/PlayerCasesTest.kt `allNineGoldenSequencesMatchExactly` | pass |
| Walk scopes `all`, `level`, `island` | setting | walk.js (scope) | core/walk/WalkSettings.kt `WalkScope`, core/walk/RoutePlanner.kt | core-test/playback/LessonEngineTest.kt `crossesIslandBoundariesWithoutStopping` | pass |
| Sleep timer | setting | none in web | app/ui/screens/PlayerScreen.kt `SleepTimer`, core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `sleepTimerEndOfIslandPausesAtTheBoundary` | IMPROVED: Android addition. pass |
| Phase announcements, long-sentence time, lock screen text | setting | none in web | app/data/NativePrefs.kt (`announce_phases`, `long_sentence_time`, `lock_screen_text`) | core-test/walk/PlayerCasesTest.kt `announceAddsTitleOnlyForFirstLineOrStart` | IMPROVED: Android addition. pass |
| Media session controls (notification, headset, lock screen) | screen | background.js (MediaSession) | app/playback/PlaybackService.kt, app/playback/SessionContract.kt | android-test/PlaybackJourneyTest.kt | pass (whole suite) |
| Routine editor (listen order, repeat, shadow, recall) | screen | app.js:350 `walkView` | app/ui/screens/PlayerScreen.kt `RoutineEditor` | app-test/PlayerContractTest.kt `routinesRoundTripThroughWebWalkFields` | pass |

## 4. Pause, skip, resume and bookmark

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| Pause during an answer gap resumes the same exercise | screen | app.js:67 `pauseGap`, background.js | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `pauseInAnswerGapResumesTheRemainderOfTheSameExercise` | pass |
| Skip and previous | action | app.js:201 `advanceWalk`, app.js:938 | core/playback/LessonEngine.kt, app/ui/screens/PlayerScreen.kt `Transport` | core-test/playback/LessonEngineTest.kt `skipDuringFinalSilenceMovesToTheNextLineWithoutDuplicateCredit`, `nextAndPreviousIslandAndRestart` | pass |
| Bookmark field `walk.id` and `walk.done` | field | app.js:141, 149-157 `walkPoint`, `walkLoad` | core/walk/WalkSettings.kt, core/session/WalkActions.kt | core-test/walk/WalkSettingsTest.kt `invalidValuesAreReplacedAndBookmarkValidated` | pass |
| Bookmark moves only after the full Japanese finishes | field | app.js:259 `heardWalk`, app.js:213 `walkCredit` | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `creditsOnlyCompletedJapaneseAndAdvancesBookmarkAfterFinish` | pass |
| Resume after a session interruption | screen | app.js:173 `walkResume` | app/playback/LessonCoordinator.kt, app/data/NativePrefs.kt (`checkpoint`) | android-test/PlaybackJourneyTest.kt | pass (whole suite) |
| Stop, reopen the next day, continue (acceptance journey 4) | screen | app.js:173 `walkResume` | app/ui/screens/IslandsScreen.kt (Continue card), app/playback/LessonCoordinator.kt | device script `tools/web-roundtrip/run.sh` (force-stop, device clock +24 h on both emulators, reopen, Resume audio plays the same sentence) | pass |
| Headset-style media keys with the display off | action | background.js (media session handlers) | app/playback/PlaybackService.kt, app/playback/LessonPlayer.kt | device script `tools/media-keys.sh` (play, pause in the answer gap, 30 s, play, next, previous both ways) | pass |
| Display off for an hour across island boundaries, offline, in Doze | screen | background.js | app/playback/PlaybackService.kt, app/playback/ExoAudioSink.kt | device script `tools/device-soak.sh` (60 minutes, 13 samples) | pass |
| `checkpoint` and `restoreCheckpoint` (restore point) | action | app.js:471-477 | app/data/NativePrefs.kt (`checkpoint`), app/data/BackupManager.kt | android-test/MigrationTest.kt `interruptedUpgradeRollsBackAndCanBeRetried` | pass |
| `next-level` | action | app.js:533 | core/playback/LessonEngine.kt (next island), core/walk/RoutePlanner.kt | core-test/playback/LessonEngineTest.kt `crossesIslandBoundariesWithoutStopping` | pass |
| `tomorrow` (review dates) | field | app.js:661 | core/progress/Progress.kt, core/time/Days.kt | core-test/words/ScheduleEdgesTest.kt | pass (whole suite) |

## 5. Backup import/export and data safety

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| Backup screen | screen | app.js:662 `exportFile`, app.js:680 `importJSON` | app/ui/screens/BackupScreen.kt, app/data/BackupManager.kt. IMPROVED: import preview, pre-import safety backup and rollback | android-test/BackupImportTest.kt `previewCommitAndReimportAreIdempotent` | pass |
| `export-json` | action | app.js:533 | app/data/BackupManager.kt `exportWeb`, `exportNative`; core/backup/BackupFile.kt `webExport` | core-test/backup/BackupTest.kt `exportHasWebKeyOrderAndNoSecrets` | pass |
| `import-json` | action | app.js:533, 680 | app/data/BackupManager.kt `stage`, `commit`; core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `legacyFixtureMigratesLikeTheWebApp`; device script `tools/web-roundtrip/run.sh`: a backup exported by the real website, picked with the system file picker, preview checked, imported and resumed | pass |
| `export-recovery` | action | app.js:533 | app/data/BackupManager.kt `exportRecovery` | android-test/BackupImportTest.kt | pass (whole suite) |
| Reset all progress | action | none in web | app/data/BackupManager.kt `reset`, BackupScreen (type RESET) | android-test/BackupImportTest.kt `resetKeepsASafetyBackupThenClearsLearnerDataKeysAndRecordings` | IMPROVED: Android addition, safety backup first. pass |
| Local safety backups list | screen | none in web | app/data/BackupManager.kt `localBackups`, `writeLocal` | android-test/BackupImportTest.kt `resetKeepsASafetyBackupThenClearsLearnerDataKeysAndRecordings` | IMPROVED: Android addition. pass |
| Schema upgrade v1 to v2 | field | none in web | app/data/UserDatabase.kt | android-test/MigrationTest.kt `v1ToV2KeepsLearnerData` | IMPROVED: Android addition. pass |
| API keys never enter a backup | field | app.js:14-16 (`secrets`) | app/data/SecretStore.kt | core-test/backup/BackupTest.kt `exportHasWebKeyOrderAndNoSecrets` | pass |
| Persisted `version` (must be 1) | field | app.js:666 | core/backup/WebNormaliser.kt, core/backup/BackupFile.kt | core-test/backup/BackupTest.kt `rejectsWrongVersionDamagedInputAndOversize` | pass |
| `activeIslandId` | field | app.js:10 | core/backup/UserState.kt | core-test/backup/BackupTest.kt `roundTripIsIdempotent` | pass |
| `tab` | field | app.js:10, 673 | core/backup/UserState.kt (kept as web value) | core-test/backup/BackupTest.kt `roundTripIsIdempotent` | pass |
| `settings` | field | app.js:10, 666 | core/backup/UserState.kt `settings`, WebNormaliser | core-test/backup/BackupTest.kt `settingsClampAndRejectUnsafeStrings` | pass |
| `comprehension`, `speaking`, `passes` | field | app.js:666 | core/backup/UserState.kt, WebNormaliser | core-test/backup/BackupTest.kt `roundTripIsIdempotent` | pass |
| `favorites` | field | app.js:666 | core/backup/UserState.kt, WebNormaliser | core-test/backup/BackupTest.kt `roundTripIsIdempotent` | pass |
| `mnemonics`, `vocabMissed` | field | app.js:666 | core/backup/UserState.kt, WebNormaliser | core-test/words/WordsRoundTripTest.kt (closest) | pass (whole suite) |
| `customIslands`, `customSentences` (limits 300 and 5000) | field | app.js:666 | core/backup/UserState.kt, WebNormaliser | core-test/backup/BackupTest.kt `duplicateIdsAreRejected`, `rejectsWrongVersionDamagedInputAndOversize` | pass |
| `activity` (per-date input, shadow, recall, practice, ids) | field | app.js:666 | core/progress/Progress.kt `DayActivity`, WebNormaliser | core-test/backup/BackupTest.kt `progressSafeJsonDropsPollutionAndInvalidDates` | pass |
| `progress` | field | app.js:10, progress.js | core/progress/Progress.kt `ProgressState`, WebNormaliser | core-test/backup/ProgressTest.kt | pass (whole suite) |
| `storyProgress` | field | app.js:10 | core/backup/UserState.kt, core/lesson/Patterns.kt, app/ui/lesson/PatternsTab.kt | core-test/lesson/PatternsTest.kt `storyProgressMatchesTheWebShapeAndRoundTrips`; core-test/backup/BackupTest.kt `unknownFieldsAreRetainedAndReported` (closest) | pass |
| `savedAt` | field | app.js:10 | core/backup/UserState.kt | core-test/backup/BackupTest.kt `roundTripIsIdempotent` | pass |
| `course` (level, unit, line, view, revision, part, grammar, memory, links, seen, retired, spoken, first, passed, scores, quiz, kanji, kanaRows, kanaRow) | field | journey.js, app.js:673 | core/backup/WebNormaliser.kt `defaultCourse`, UserState `courseLevel`, `links`, `retired` | core-test/backup/BackupTest.kt `legacyFixtureMigratesLikeTheWebApp`; core-test/course/JourneyTest.kt `every saved course change survives the web normaliser unchanged` | pass |
| `exams` (level, history, active) | field | exam.js | core/backup/WebNormaliser.kt `defaultExams`, core/exams/ExamCentre.kt | core-test/exams/ExamCentreTest.kt `saved exam state survives WebNormaliser unchanged` | pass |
| `dictionary` (word schedules, set-aside words) | field | dictionary.js | core/backup/UserState.kt `dictionary`, core/words/Vocabulary.kt | core-test/words/WordsRoundTripTest.kt `word schedules and set-aside words survive a backup round trip` | pass |
| `kanji` (mode, ruby, records, last, session) | field | kanji.js | core/backup/WebNormaliser.kt `defaultKanji`, core/words/KanjiBank.kt | core-test/words/WordsRoundTripTest.kt `kanji records, the active set, writing mode and furigana survive a backup round trip` | pass |
| `walk` | field | walk.js:10-30 | core/walk/WalkSettings.kt | core-test/walk/WalkSettingsTest.kt | pass (whole suite) |
| Unknown top-level fields kept and reported | field | none in web | core/backup/UserState.kt `retained` | core-test/backup/BackupTest.kt `unknownFieldsAreRetainedAndReported` | IMPROVED: Android addition. pass |
| Corrupt stored data kept until a valid recovery import | field | app.js:877 (`recoveryRaw`) | app/ui/screens/BackupScreen.kt ("Your saved data needs attention"), app/data/StateRepository.kt | android-test/BackupImportTest.kt `damagedBackupLeavesDataUnchanged` | pass |
| localStorage persistence and `storageOK` | field | app.js:11 | app/data/UserDatabase.kt (Room) | android-test/MigrationTest.kt | N/A (web-only: localStorage; native uses a Room database) |

## 6. Study, review, progress, builder, dictionary, kanji, exams, providers, settings, accessibility

### 6a. Screens, tabs and overlays not listed above

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| Review (due and favourites) | screen | app.js:490 `overview`, app.js:497 `dailyCard` | app/ui/screens/ReviewProgress.kt `ReviewScreen` | core-test/backup/ProgressTest.kt `rankPrioritisesDueHardItems` | pass |
| Progress (daily goal, last 7 days, level bands) | screen | app.js:531 `progressView` | app/ui/screens/ReviewProgress.kt `ProgressScreen` (cards: Kanji, Exam history, Vocabulary; course summary via app/ui/course/CourseSummary.kt). Status label and detail match progress.js (`Progress.status`) | core-test/backup/ProgressTest.kt `dailyGoalCountsDistinctLines` (status label and detail asserted in the same file); android-test/AppUiTest.kt `everyMoreDestinationOpensAndReturns` (waits for "Exam history") | pass |
| More hub (Study and Settings tabs) | screen | app.js:592 | app/ui/screens/StudyScreen.kt `StudyScreen`, app/ui/screens/MoreSettings.kt `SettingsScreen` | android-test/AppUiTest.kt `everyStudyAndSettingsDestinationOpensAndReturns` | pass |
| Settings drawer | screen | app.js:632 `settingsDrawer` | app/ui/screens/MoreSettings.kt `SettingsScreen` (includes app/ui/lesson/LessonSettings.kt `LessonSettingsSection`) | android-test/AppUiTest.kt `everyMoreDestinationOpensAndReturns` | pass |
| Online voice providers | screen | app.js:633 `providerFields` | app/tts/providers/ProvidersScreen.kt (route `providers`), ProviderCatalog.kt, RoutedSpeechRenderer.kt (wired in app/ShimaSanpoApp.kt) | core-test/providers/ProviderRoutingTest.kt; android-test/AppUiTest.kt `everyMoreDestinationOpensAndReturns`; android-test/ProviderSetupTest.kt `choosingGeminiOpensItsSetupAndSwitchesOnceReady` | pass |
| Dictionary / word list | screen | dictionary.js:96 `view` | app/ui/words/DictionaryScreen.kt (adds "Island map" and "Search sentences" links to the course), core/words/Vocabulary.kt | core-test/words/VocabularyTest.kt | pass (whole suite) |
| Kanji journey | screen | kanji.js:339 `view` | app/ui/words/KanjiScreen.kt (selection and missed-level entry), core/words/KanjiJourney.kt, KanjiBank.kt | core-test/words/KanjiTest.kt | pass (whole suite) |
| Exam centre (home, runner, results) | screen | exam.js:270 `view` | app/ui/exams/ExamsScreen.kt, ExamHome.kt, ExamRunner.kt, ExamResults.kt | core-test/exams/ExamCentreTest.kt; android-test/ProductFlowTest.kt `quickDiagnosticRunsToResultsAndIsSavedInHistory` | pass (whole suite) |
| Record panel | screen | app.js:468 `recordPanel` | app/ui/screens/RecordPanel.kt | none found | MISSING (no native test) |
| Island art and atlas | screen | art.js, atlas.js | app/ui/IslandArt.kt (art), app/ui/course/CourseAtlasUi.kt, core/course/CourseAtlas.kt `suggest` (atlas) | core-test/course/JourneyTest.kt `suggest ranks shared grammar and kanji at the level, skipping set-aside islands` (atlas only; no art test) | pass (atlas). Art: MISSING (no native test) |
| Daily card and learning controls (`deckFocus`, `levelFilter`, `sessionSize` chips) | screen | app.js:497-498 | app/ui/screens/IslandsScreen.kt (`levelFilter`), ReviewProgress.kt, app/ui/lesson/StudyTab.kt (session size and deck focus chips), app/ui/lesson/LessonSettings.kt | core-test/lesson/LessonRulesTest.kt `studyDeckAppliesFocusLevelRetiredAndReview`, `recallQueueIsCutToTheSessionSize`, `openingAnIslandResetsAnUnmatchedLevelFilter` | pass |

### 6b. Dictionary actions (`wordlist-*`, `course-*`, `kanji-*`, `exam-*` from dictionary.js)

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| `wordlist-drill`, `wordlist-due`, `wordlist-english`, `wordlist-examples`, `wordlist-line`, `wordlist-next`, `wordlist-open`, `wordlist-page`, `wordlist-park`, `wordlist-play`, `wordlist-related`, `wordlist-retry` | action | dictionary.js:25 (template), journey.js:197 | app/ui/words/DictionaryScreen.kt (`DrillView`, `WordRow`, `Examples`), core/words/Vocabulary.kt | core-test/words/VocabularyTest.kt | pass (whole suite) |
| `word-examples` | action | dictionary.js:93 | app/ui/words/DictionaryScreen.kt `Examples` | core-test/words/VocabularyTest.kt `examples prefer exact lines and fall back to the stem of a verb` | pass |
| `course-open`, `course-map`, `course-words` (links from words) | action | dictionary.js:94, 99 | `course-open`: app/ui/ExtraRoutes.kt (`openCourseUnit`, falls back to the island), app/ui/course/CourseLinks.kt. `course-map` and `course-words`: app/ui/words/DictionaryScreen.kt buttons "Island map" and "Search sentences" call `openCourseView` (CourseLinks.kt), shown on exam results too | none for the link navigation; core rules: core-test/course/JourneyTest.kt | `course-open` pass (whole suite); `course-map`, `course-words`: MISSING (no native test) |
| `kanji-open` | action | dictionary.js:100, journey.js:185 | app/ui/words/KanjiScreen.kt | core-test/words/KanjiTest.kt `focused lists open one character directly and practise the word itself` | pass |
| `exam-jp` (Japanese text toggle) | action | dictionary.js:50, exam.js:140 | app/ui/exams/ExamWidgets.kt | core-test/exams/ExamCentreTest.kt `explanations split into Japanese readings and English` | pass |

### 6c. Kanji actions

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| `kanji-advance`, `kanji-again`, `kanji-back`, `kanji-batch`, `kanji-check`, `kanji-codes`, `kanji-english`, `kanji-filter`, `kanji-jump`, `kanji-list`, `kanji-mode`, `kanji-open`, `kanji-page`, `kanji-retry`, `kanji-sentence`, `kanji-start`, `kanji-view`, `kanji-word`, `kanji-next`, `kanji-query`, `kanji-source`, `kanji-level`, `kanji-grid` | action | kanji.js:148 (template), kanji.js:209-225, 388 | app/ui/words/KanjiScreen.kt (`hub`, `study`, `Quiz`, `Grid`), core/words/KanjiBank.kt, KanjiJourney.kt | core-test/words/KanjiTest.kt | pass (whole suite) |
| `kanji-text`, `kanji-missed` (from exams) | action | exam.js:116, 187 | app/ui/words/KanjiScreen.kt, app/ui/exams/ExamResults.kt ("Kanji from missed questions"), ExamHome.kt ("Study kanji from recent N mistakes"), core/exams/ExamModels.kt | core-test/words/KanjiTest.kt `exam mistakes put tested characters first and a later right answer supersedes them` | pass |
| `kanji-island` (CSS hook) | action | kanji.css:85 | app/ui/words/KanjiScreen.kt | none | N/A (web-only CSS class, not a handler) |
| Furigana / ruby preference (`kanji.ruby`, `kanji.mode`) | setting | kanji.js:155, 388 | app/ui/words/KanjiScreen.kt `Preferences`, core/words/KanjiWriting.kt | core-test/words/KanjiWritingTest.kt | pass (whole suite) |

### 6d. Exam actions

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| `exam-all`, `exam-confirm`, `exam-continue`, `exam-diagnostic`, `exam-discard`, `exam-drill`, `exam-drills`, `exam-explain`, `exam-go`, `exam-history`, `exam-home`, `exam-keep`, `exam-options`, `exam-practice`, `exam-preview`, `exam-replay`, `exam-resume`, `exam-retry`, `exam-reveal`, `exam-submit`, `exam-test`, `exam-timed`, `exam-warn`, `exam-level`, `exam-skill`, `exam-clock` | action | exam.js:81 (template), exam.js:180, 217, 244 | app/ui/exams/ExamHome.kt, ExamRunner.kt, ExamResults.kt, ExamWidgets.kt, core/exams/ExamCentre.kt | core-test/exams/ExamCentreTest.kt | pass (whole suite) |

### 6e. Course journey actions (journey.js)

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| `course-active`, `course-advance`, `course-build`, `course-context`, `course-date`, `course-final`, `course-grammar`, `course-grammar-known`, `course-grammar-test`, `course-help`, `course-level`, `course-map`, `course-open`, `course-park`, `course-rating`, `course-retell`, `course-row`, `course-start`, `course-unit`, `course-audio`, `course-stop` | action | journey.js:97 (template), journey.js:105, 346, app.js:604 | app/ui/course/CourseScreen.kt `CourseController.act` and CourseMap.kt, CourseLesson.kt, CourseQuiz.kt, CourseRecorder.kt; core/course/Journey.kt (handlers found by name: advance, build, context, final, grammar, grammar-known, grammar-test, help, level, map, open, park, rating, retell, row, start, unit; audio and stop in CourseScreen.kt/CourseLesson.kt). `course-active` and `course-date` were not found as handlers; `active` and `date` are `CourseState` memory fields | core-test/course/JourneyTest.kt (14 web-derived cases, e.g. `a missed unit check schedules the island and its example line for today`) | pass |

### 6f. Settings (`defaults.settings`, app.js:10)

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| `spacing` | setting | app.js:10 | app/ui/lesson/LessonSettings.kt toggle "Space between words", core/lesson/LessonRules.kt `spacing`, read in DictionaryScreen.kt and KanjiScreen.kt | core-test/lesson/LessonRulesTest.kt `spacingJoinsOrRemovesWordSpaces`, `lessonSettingsRoundTripThroughTheNormaliser` | pass |
| `romaji` | setting | app.js:10 | app/ui/screens/MoreSettings.kt, PlayerScreen.kt, IslandScreen.kt | none found | MISSING (no native test) |
| `autoAudio` | setting | app.js:10 | app/ui/screens/MoreSettings.kt, IslandScreen.kt | none found | MISSING (no native test) |
| `dark` | setting | app.js:10 | app/ui/screens/MoreSettings.kt, app/ui/AppRoot.kt, app/ui/theme/Theme.kt | none found | MISSING (no native test) |
| `fontSize` (30 to 68) | setting | app.js:10 | app/ui/screens/MoreSettings.kt | core-test/backup/BackupTest.kt `settingsClampAndRejectUnsafeStrings` | pass |
| `speed` (0.7 to 1.1) | setting | app.js:10 | app/ui/screens/MoreSettings.kt, PlayerScreen.kt | core-test/backup/BackupTest.kt `settingsClampAndRejectUnsafeStrings` | pass |
| `shadowReps` | setting | app.js:10 | app/ui/screens/PlayerScreen.kt, core/walk/WalkSettings.kt `PracticeSettings` | core-test/walk/PlayerCasesTest.kt `repeatGapZeroFallsBackTo2500AndShadowNeedsTwoPlays` | pass |
| `shadowGap` | setting | app.js:10 | app/ui/screens/PlayerScreen.kt | core-test/walk/PlayerCasesTest.kt | pass (whole suite) |
| `handsFreeGap` | setting | app.js:10 | app/ui/screens/PlayerScreen.kt | core-test/walk/PlayerCasesTest.kt | pass (whole suite) |
| `handsFreeJpReps` | setting | app.js:10 | app/ui/screens/PlayerScreen.kt | core-test/walk/PlayerCasesTest.kt | pass (whole suite) |
| `listeningStage` | setting | app.js:10 | app/ui/lesson/LessonSettings.kt ("Listening stage"), StudyTab.kt `StagePicker` | core-test/lesson/LessonRulesTest.kt `stageLabelsAndEnglishVisibility`, `lessonSettingsRoundTripThroughTheNormaliser` | pass |
| `practiceRound` | setting | app.js:10 | app/ui/screens/MoreSettings.kt, IslandScreen.kt | none found | MISSING (no native test) |
| `dailyGoal` | setting | app.js:10 | app/ui/screens/ReviewProgress.kt | core-test/backup/ProgressTest.kt `dailyGoalCountsDistinctLines` | pass |
| `deckFocus` | setting | app.js:10 | app/ui/lesson/LessonSettings.kt, StudyTab.kt, core/lesson/LessonRules.kt `deckFocus` | core-test/lesson/LessonRulesTest.kt `studyDeckAppliesFocusLevelRetiredAndReview` | pass |
| `levelFilter` | setting | app.js:10 | app/ui/screens/IslandsScreen.kt | none found | MISSING (no native test) |
| `sessionSize` | setting | app.js:10 | app/ui/lesson/LessonSettings.kt, StudyTab.kt, core/lesson/LessonRules.kt `sessionSize` | core-test/lesson/LessonRulesTest.kt `recallQueueIsCutToTheSessionSize`, `shadowLoopEndOfIslandAndSessionSize` | pass |
| `inputOnly` | setting | app.js:10 | app/ui/screens/MoreSettings.kt, IslandScreen.kt | core-test/lesson/LessonRulesTest.kt `inputOnlyStudyLoopHearsTwoSentencesOnceEachThenStops` | pass |
| `keepScreenOn` | setting | app.js:10 | foreground media service | none | N/A (web-only wake lock) |
| `provider` | setting | app.js:10 | app/tts/providers/ProvidersScreen.kt, ProviderRouting.kt | core-test/providers/ProviderErrorsTest.kt `providerIdsMatchTheWebSetting` | pass (XML seen: 18 tests, 0 failures) |
| `browserVoiceURI` | setting | app.js:10 | per-language device voice (`ja_voice`, `en_voice`) | none | N/A (web-only: browser voice URI) |
| `geminiVoice` | setting | app.js:10 | app/tts/providers/ProvidersScreen.kt, core/providers/GeminiTts.kt | core-test/providers/GeminiTtsTest.kt | pass (whole suite) |
| `aivisUrl`, `aivisSpeaker` | setting | app.js:10 | app/tts/providers/ProvidersScreen.kt `LocalServerFields`, core/providers/LocalVoiceServer.kt | core-test/providers/LocalVoiceServerTest.kt | pass (whole suite) |
| `voicevoxUrl`, `voicevoxSpeaker` | setting | app.js:10 | same as above | core-test/providers/LocalVoiceServerTest.kt | pass (whole suite) |
| `azureRegion`, `azureVoice` | setting | app.js:10 | app/tts/providers/ProvidersScreen.kt, core/providers/AzureTts.kt | core-test/providers/CloudProvidersTest.kt | pass (whole suite) |
| `openaiModel`, `openaiVoice` | setting | app.js:10 | app/tts/providers/ProvidersScreen.kt, core/providers/OpenAiTts.kt | core-test/providers/CloudProvidersTest.kt | pass (whole suite) |
| `elevenVoiceId` | setting | app.js:10 | app/tts/providers/ProvidersScreen.kt, core/providers/ElevenLabsTts.kt | core-test/providers/CloudProvidersTest.kt | pass (whole suite) |
| `geminiKey`, `azureKey`, `openaiKey`, `elevenKey` (memory only) | setting | app.js:14-16 | app/data/SecretStore.kt | core-test/backup/BackupTest.kt `exportHasWebKeyOrderAndNoSecrets` | pass |
| Provider consent and device-voice default | setting | none in web | app/tts/providers/ProviderPrefs.kt, core/providers/ProviderRouting.kt | core-test/providers/ProviderRoutingTest.kt `deviceVoiceUnlessChosenAndConsented` | IMPROVED: Android addition (consent before cloud). pass |

### 6g. Accessibility

| Item | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| Live-region status for player errors | screen | app.js:63-66 (`#audio-status`) | app/ui/screens/PlayerScreen.kt (`liveRegion = Polite`) | none | MISSING (no native test) |
| `aria-pressed` and `role=group` on stage picker | screen | app.js:467 | Material components with TalkBack semantics | none | MISSING (no native test) |

## Web test cases mapped to native tests

Names are shortened from `web/tests/*.test.mjs` (line numbers are the `test(` line). "closest" means mapped by rule and name, not by comparing assertions.

### progress.test.mjs (13)

| Web test | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| legacy progress is honestly labelled and clearing it does not remigrate it | test | progress.test.mjs:13 | core/progress/Progress.kt, WebNormaliser | core-test/backup/BackupTest.kt `compactDoesNotRemigrateClearedLegacyKnown` | pass |
| only unaided listening success on two different days establishes checked knowledge | test | progress.test.mjs:22 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `unaidedListeningOnTwoDaysIsCheckedKnown` | pass |
| replay and recall do not impersonate listening-check evidence | test | progress.test.mjs:39 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `hintedOrReadingChecksNeverCreateListeningEvidence` | pass |
| missing hint information cannot establish unaided evidence | test | progress.test.mjs:50 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `hintedOrReadingChecksNeverCreateListeningEvidence` (closest) | pass |
| a missed unaided listening check resets checked evidence | test | progress.test.mjs:57 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `missResetsListeningButNotManualKnown` | pass |
| a failed new listening check retires old inferred knowledge | test | progress.test.mjs:71 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `missResetsListeningButNotManualKnown` (closest) | pass |
| easy parks a self-known sentence and restore only unparks it | test | progress.test.mjs:77 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `parkingAndDue` | pass |
| review dates are real calendar dates and honour scheduled learning reviews | test | progress.test.mjs:86 | core/time/Days.kt | core-test/words/ScheduleEdgesTest.kt, core-test/backup/ProgressTest.kt `midnightAndTimezoneChangeUseTheNewLocalDate` | pass |
| overview counts distinct sentences | test | progress.test.mjs:99 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `dailyGoalCountsDistinctLines` | pass |
| normalisation drops invalid dates | test | progress.test.mjs:118 | core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `progressSafeJsonDropsPollutionAndInvalidDates` | pass |
| invalid activity and corrupt resume values do not break progress | test | progress.test.mjs:135 | core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `progressSafeJsonDropsPollutionAndInvalidDates` | pass |
| every update is immutable and invalid events do not grant progress | test | progress.test.mjs:146 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `invalidEventsReturnTheSameState` | pass |
| ranking prioritises due hard items while keeping parked items out of the way | test | progress.test.mjs:160 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `rankPrioritisesDueHardItems` | pass |

### background.test.mjs (11)

| Web test | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| prepares one real mono WAV | test | background.test.mjs:80 | core/audio/Wav.kt | core-test/audio/WavTest.kt `lessonIsOneMono16BitWavWithBakedSilence` (closest; de-duplication and speed not asserted) | pass |
| real native events drive state; visibility hiding does not pause or change the source | test | background.test.mjs:109 | app/playback/PlaybackService.kt | android-test/PlaybackJourneyTest.kt | pass (whole suite) (IMPROVED: screen-off is the normal path) |
| onHeard requires full native played coverage and never counts a seek skip or loop twice | test | background.test.mjs:121 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `seekingOverALineGivesNoCredit`, `duplicateSinkEventsCreditOnce` | pass |
| settings snapshot is stable | test | background.test.mjs:138 | core/walk/ClipPlanner.kt | core-test/playback/LessonEngineTest.kt `routineChangeMidSessionKeepsTheCurrentLine` | pass |
| external abort settles an uncooperative generation promptly; clear releases the prepared URL | test | background.test.mjs:152 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `staleSynthesisAfterNavigationIsDiscarded`, core-test/providers/ProviderErrorsTest.kt `cancellingARenderClosesTheConnectionPromptly` | pass |
| stop retains the prepared download | test | background.test.mjs:162 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `stopKeepsPlaceAndPlayRebuilds` | pass |
| unsupported device | test | background.test.mjs:172 | none | none | N/A (web-only: browser capability check) |
| actual listening duration | test | background.test.mjs:187 | core/session/WalkActions.kt | core-test/session/SessionRulesTest.kt `speaking time grows only the learner's turn and never shortens it` (closest) | pass |
| MediaSession controls seek actual cue boundaries; unsupported session is harmless | test | background.test.mjs:201 | app/playback/PlaybackService.kt | android-test/PlaybackJourneyTest.kt | pass (whole suite) |
| native play denial is reported honestly and retains a usable download | test | background.test.mjs:215 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `persistentCorruptionStopsWithThePlaceKept` (closest) | pass |
| visible title strips kanji while hidden standard speech is passed intact to the engine | test | background.test.mjs:223 | app/ui/screens/PlayerScreen.kt | app-test/PlayerContractTest.kt `guidedAndRecallHideTheJapaneseAnswerDuringThePrompt` (closest) | pass |

### engine.test.mjs (14)

| Web test | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| Japanese v2 cache entries remain usable without keys or network | test | engine.test.mjs:103 | app/tts/ClipCache.kt | core-test/providers/ProviderErrorsTest.kt `cacheKeyCoversEveryVoiceChoice` | pass |
| English Azure uses English SSML | test | engine.test.mjs:119 | core/providers/AzureTts.kt | core-test/providers/CloudProvidersTest.kt `azureEnglishUsesSoniaAndProsodyRate` | pass |
| Explicit English voice choice is represented in both request and cache | test | engine.test.mjs:137 | core/providers/ProviderRouting.kt | core-test/providers/ProviderErrorsTest.kt `cacheKeyCoversEveryVoiceChoice` | pass |
| Gemini English and Japanese have distinct prompts/cache | test | engine.test.mjs:146 | core/providers/GeminiTts.kt | core-test/providers/GeminiTtsTest.kt `englishLinesAskForBritishEnglishAndTheLearnersPace` | pass |
| Legacy Gemini PCM English requests retain WAV conversion | test | engine.test.mjs:161 | core/providers/GeminiTts.kt | core-test/providers/GeminiTtsTest.kt `legacyModelUsesGenerateContentAndL16Rate` | pass |
| OpenAI English requests use English instructions and selected English voice | test | engine.test.mjs:172 | core/providers/OpenAiTts.kt | core-test/providers/CloudProvidersTest.kt `openAiSendsBearerKeyAndAsksForRawPcm` | pass |
| ElevenLabs keeps Japanese v2 and explicitly requests English on a supported model | test | engine.test.mjs:183 | core/providers/ElevenLabsTts.kt | core-test/providers/CloudProvidersTest.kt `elevenEnglishUsesFlashWithLanguageCodeAndSpeed` | pass |
| Local Japanese-only providers reject English before speaker discovery or speech fallback | test | engine.test.mjs:197 | core/providers/LocalVoiceServer.kt | core-test/providers/LocalVoiceServerTest.kt `englishIsRefusedWithoutAnyRequest` | pass |
| Prepared clips never silently fall back on missing keys | test | engine.test.mjs:207 | core/providers/ProviderRouting.kt | core-test/providers/ProviderErrorsTest.kt `missingKeyFailsWithoutAnyRequest` | pass |
| Abort during English audio download settles without caching or device fallback | test | engine.test.mjs:220 | core/providers/ProviderHttp.kt | core-test/providers/ProviderErrorsTest.kt `cancellingARenderClosesTheConnectionPromptly` | pass |
| Device speech watchdog excludes hidden time and never repeats the utterance on return | test | engine.test.mjs:235 | app/tts/DeviceSpeechRenderer.kt | core-test/playback/LessonEngineTest.kt `delayedSynthesisIsReportedAsUnderrunAndThenContinues` (closest) | N/A (web-only hidden-tab timing; IMPROVED: Media3 timeline has no hidden state) |
| Visible speech failure still has a finite watchdog and removes listeners | test | engine.test.mjs:258 | app/tts/DeviceSpeechRenderer.kt | core-test/providers/ProviderErrorsTest.kt `slowProviderTimesOut` (closest) | pass |
| Audio watchdog excludes hidden time | test | engine.test.mjs:270 | none | none | N/A (web-only hidden-tab timing) |
| Stop while hidden cancels existing device speech and cleans up without replaying | test | engine.test.mjs:290 | app/playback/PlaybackService.kt | core-test/playback/LessonEngineTest.kt `stopKeepsPlaceAndPlayRebuilds` (closest) | N/A (web-only hidden-tab behaviour) |

### app.test.mjs (88 named cases)

| Web test | Kind | Web source | Native destination | Native test | Result |
|---|---|---|---|---|---|
| existing progress | test | app.test.mjs:200 | core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `legacyFixtureMigratesLikeTheWebApp` | pass |
| marking known and clearing it persist honestly without inflating daily practice | test | app.test.mjs:213 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `missResetsListeningButNotManualKnown` (closest) | pass |
| too-easy sentences are parked from learning | test | app.test.mjs:223 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `parkingAndDue` | pass |
| reading and aided listening record practice but never claim unaided known status | test | app.test.mjs:236 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `hintedOrReadingChecksNeverCreateListeningEvidence` | pass |
| unaided listening needs successful answers on separate days | test | app.test.mjs:246 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `unaidedListeningOnTwoDaysIsCheckedKnown` | pass |
| a revealed kana hint remains aided after saving and resuming the unfinished question | test | app.test.mjs:258 | core/session/Study.kt | core-test/session/SessionRulesTest.kt (closest) | pass (whole suite) |
| default practice is two sentences and daily progress counts distinct sentences | test | app.test.mjs:267 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `dailyGoalCountsDistinctLines` | pass |
| daily-goal and reading settings save as valid types and survive reload | test | app.test.mjs:278 | core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `settingsClampAndRejectUnsafeStrings` | pass |
| visibility loss leaves active shadow playback running and completed input progress saves | test | app.test.mjs:284 | app/playback/PlaybackService.kt | android-test/PlaybackJourneyTest.kt | pass (whole suite) |
| hidden-page cleanup invalidates pending microphone permission and stops mic-check recognition | test | app.test.mjs:299 | core/ai/SpeechRules.kt, app/ui/ai/SpeechCapture.kt | core-test/ai/SpeechRulesTest.kt `stopInvalidatesAPendingPermission` | pass |
| a stale recognizer end cannot prevent the active microphone from stopping when hidden | test | app.test.mjs:312 | core/ai/SpeechRules.kt, app/ui/ai/SpeechCapture.kt | core-test/ai/SpeechRulesTest.kt `staleEndCannotClearTheActiveSession` | pass |
| prepared-audio heard cues count Japanese exposure | test | app.test.mjs:326 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `creditsOnlyCompletedJapaneseAndAdvancesBookmarkAfterFinish` | pass |
| backup restore preserves progress | test | app.test.mjs:336 | core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `roundTripIsIdempotent`, android-test/BackupImportTest.kt | pass |
| invalid backup leaves existing progress and custom content untouched | test | app.test.mjs:349 | app/data/BackupManager.kt | android-test/BackupImportTest.kt `damagedBackupLeavesDataUnchanged` | pass |
| imported fractional cursors are integers and imported question options are regenerated | test | app.test.mjs:357 | core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `settingsClampAndRejectUnsafeStrings` (closest) | pass |
| storage failures are reported truthfully while keeping session progress and export usable | test | app.test.mjs:367 | app/data/UserDatabase.kt | android-test/MigrationTest.kt | N/A (web-only localStorage failure; native uses Room) |
| connected-story steps survive save/load without being counted as listening-test proof | test | app.test.mjs:379 | core/lesson/Patterns.kt, core/backup/WebNormaliser.kt (`storyProgress`) | core-test/lesson/PatternsTest.kt `twoStoryFollowedSurvivesSaveAndLoadWithoutKnownProof` | pass |
| corrupt saved data is preserved until a valid recovery import | test | app.test.mjs:388 | app/ui/screens/BackupScreen.kt | android-test/BackupImportTest.kt `damagedBackupLeavesDataUnchanged` (closest) | pass |
| all levels have unique stable islands | test | app.test.mjs:405 | core/content/ContentValidator.kt | core-test/course/JourneyTest.kt `levels have stable islands, 15 lines each and 3 + 6 checks (app_test 405, 541)` | pass |
| manual skip persists across reload and backup without credit | test | app.test.mjs:430 | core/session/WalkActions.kt | core-test/course/JourneyTest.kt `manual skip persists across reload without credit, then restores progress (app_test 430)` | pass |
| two fresh situations require both answers and preserve support through reload | test | app.test.mjs:447 | core/course/Journey.kt, app/ui/course/CourseLesson.kt | core-test/course/JourneyTest.kt `two fresh situations require both answers and keep support through reload (app_test 447)` | pass |
| wrong answer offers review and retains the first result when retried | test | app.test.mjs:462 | core/session/Study.kt | core-test/session/SessionRulesTest.kt `practice answers adjust comprehension and record a check` (closest) | pass |
| all placement and checkpoint questions render | test | app.test.mjs:472 | core/course/Journey.kt, CourseBook.kt, app/ui/course/CourseQuiz.kt | core-test/course/JourneyTest.kt `placement and checkpoint questions gate listening and results reload (app_test 472)` | pass |
| parked course lines leave the queue | test | app.test.mjs:488 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `parkingAndDue` | pass |
| Practice cannot give listening credit for an unplayed line | test | app.test.mjs:498 | core/session/Study.kt | core-test/session/SessionRulesTest.kt (closest) | pass (whole suite) |
| manual island form validates all lines before saving | test | app.test.mjs:506 | core/builder/IslandBuilder.kt | core-test/builder/IslandBuilderTest.kt `web test - validates all lines before saving` | pass |
| malformed course records do not embed untrusted backup strings or break old saves | test | app.test.mjs:521 | core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `settingsClampAndRejectUnsafeStrings` (closest) | pass |
| kana guide and writing preference persist separately from the legacy deck | test | app.test.mjs:527 | core/words/KanjiWriting.kt | core-test/words/WordsRoundTripTest.kt | pass (whole suite) |
| 620 islands have 15 distinct study lines | test | app.test.mjs:541 | core/content/ContentValidator.kt | core-test/course/JourneyTest.kt `levels have stable islands, 15 lines each and 3 + 6 checks (app_test 405, 541)` (15 lines per island; distinctness not read) | pass |
| study-line grammar and follow-kana prompts (two cases) | test | app.test.mjs:547-554 | core/course/Journey.kt, app/ui/course/CourseLesson.kt (follow step); no JourneyTest case was found for lines 547-554 by name | none found | MISSING (no native test) |
| bulk skip and undo across reload preserve studied lines | test | app.test.mjs:557 | core/session/WalkActions.kt | core-test/course/JourneyTest.kt `bulk skip and undo keep studied lines and grammar skips (app_test 557)` | pass |
| later memory requires a second day | test | app.test.mjs:572 | core/progress/Progress.kt | core-test/backup/ProgressTest.kt `unaidedListeningOnTwoDaysIsCheckedKnown` (closest) | pass |
| grammar practice cannot stand in for an island pass or spoken evidence | test | app.test.mjs:588 | core/course/Journey.kt | core-test/course/JourneyTest.kt `grammar practice cannot stand in for an island pass or spoken evidence (app_test 588)` | pass |
| vocabulary skill scheduling survives backups | test | app.test.mjs:596 | core/words/Vocabulary.kt | core-test/words/WordsRoundTripTest.kt | pass (whole suite) |
| exam centre keeps five full papers per level with independent skills and no exact repeat within a form | test | app.test.mjs:608 | core/exams/ExamCentre.kt | core-test/exams/ExamCentreTest.kt `bank has five full papers per level with the web skill counts` | pass |
| timed mock hides answers | test | app.test.mjs:625 | core/exams/ExamCentre.kt | core-test/exams/ExamCentreTest.kt `timed mock keeps order and answers on resume, enforces sections, breaks and the audio lock` | pass |
| diagnostic feedback and untimed scripts | test | app.test.mjs:645 | core/exams/ExamCentre.kt | core-test/exams/ExamCentreTest.kt `untimed listening needs a play or the script, which counts as help` | pass |
| sparse persistence keeps old and new evidence even at the end of a very large deck | test | app.test.mjs:657 | core/backup/WebNormaliser.kt | core-test/backup/BackupTest.kt `roundTripIsIdempotent` (closest) | pass |
| all twenty timed forms run through their real section boundaries | test | app.test.mjs:665 | core/exams/ExamCentre.kt | core-test/exams/ExamCentreTest.kt `all twenty timed forms run through their section boundaries, playback gates and scoring` | pass |
| interrupted timed listening never grants a play or opens a silent answer | test | app.test.mjs:689 | core/exams/ExamCentre.kt | core-test/exams/ExamCentreTest.kt `an exam left open closes only the expired section and waits for the next start` (closest) | pass |
| all grammar prompts have a single blank | test | app.test.mjs:696 | core/content/ContentValidator.kt | none found | MISSING (no native test) |
| a retained item requires unaided evidence on two different days | test | app.test.mjs:707 | core/words/Vocabulary.kt | core-test/words/VocabularyTest.kt `answers step through 1 3 7 14 30 and 60 days and never inflate on the same day` (closest) | pass |
| the full dictionary covers every level with valid kana | test | app.test.mjs:714 | core/words/Vocabulary.kt | core-test/words/VocabularyTest.kt `the full dictionary covers every level with valid kana and single identifiers` | pass |
| backup round trip includes word schedules | test | app.test.mjs:727 | core/backup/WebNormaliser.kt | core-test/words/WordsRoundTripTest.kt `word schedules and set-aside words survive a backup round trip` | pass |
| a continuous walk crosses N5 into N4 and resumes the unfinished line after reload | test | app.test.mjs:746 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `crossesIslandBoundariesWithoutStopping` | pass |
| a walk skips a retired island and individual parked sentences in course order | test | app.test.mjs:779 | core/walk/RoutePlanner.kt | core-test/playback/LessonEngineTest.kt (closest) | pass (whole suite) |
| finishing the final N2 line ends the walk without wrapping or awarding mastery | test | app.test.mjs:797 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `endOfRouteStopsClearlyWithoutWrapping` | pass |
| walk repeat waits for the last Japanese repeat before advancing | test | app.test.mjs:813 | core/walk/ClipPlanner.kt | core-test/walk/PlayerCasesTest.kt `repeatGapZeroFallsBackTo2500AndShadowNeedsTwoPlays` | pass |
| walk recall leaves time to answer and gives no Japanese listening credit for English | test | app.test.mjs:831 | core/walk/ClipPlanner.kt | core-test/walk/PlayerCasesTest.kt `neverReadsJapaneseWithEnglishVoice` (closest) | pass |
| leaving a walk opens the same line in practice | test | app.test.mjs:850 | app/ui/screens/PlayerScreen.kt (`openIsland`) | none found | MISSING (no native test) |
| walk scope limits the route and linked personal islands follow their parent when mixed in | test | app.test.mjs:874 | core/walk/RoutePlanner.kt | core-test/session/SessionRulesTest.kt `walk point syncs the course cursor and active island` (closest) | pass |
| the Islands home contains the entire mapped course and one player route with stable line IDs | test | app.test.mjs:896 | app/ui/screens/IslandsScreen.kt | android-test/AppUiTest.kt `onboardingThenIslandsThenIsland` (closest) | pass |
| island (case at :917) | test | app.test.mjs:917 | app/ui/screens/IslandScreen.kt | android-test/AppUiTest.kt (closest) | pass (whole suite) |
| walk skip acts on the visible line during a gap and undo restores its prior evidence | test | app.test.mjs:938 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `skipDuringFinalSilenceMovesToTheNextLineWithoutDuplicateCredit` | pass (undo: no native undo found) |
| prepared walks cross boundaries | test | app.test.mjs:958 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `crossesIslandBoundariesWithoutStopping` | pass |
| interrupted playback of a personal island | test | app.test.mjs:988 | core/walk/RoutePlanner.kt | core-test/playback/LessonEngineTest.kt `routineChangeMidSessionKeepsTheCurrentLine` (closest) | pass |
| English-only walk saves the next line across islands without Japanese listening or review credit | test | app.test.mjs:1004 | core/walk/ClipPlanner.kt | core-test/walk/PlayerCasesTest.kt (closest) | pass (whole suite) |
| bilingual walk resumes the English cue after interruption and advances once Japanese finishes | test | app.test.mjs:1022 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `pauseInAnswerGapResumesTheRemainderOfTheSameExercise` | pass |
| English-only prepared tracks move the bookmark only for fully heard translations | test | app.test.mjs:1035 | core/playback/LessonEngine.kt | core-test/playback/LessonEngineTest.kt `creditsOnlyCompletedJapaneseAndAdvancesBookmarkAfterFinish` (closest) | pass |
| English is available on island lines (case at :1052) | test | app.test.mjs:1052 | app/ui/screens/IslandScreen.kt | none found | MISSING (no native test) |
| English word and sentence answers only become audible after the exercise is answered | test | app.test.mjs:1070 | app/ui/screens/IslandScreen.kt | none found | MISSING (no native test) |
| kanji reading (case at :1084) | test | app.test.mjs:1084 | core/words/KanjiBank.kt | core-test/words/KanjiTest.kt `the bank holds every island, vocabulary and exam character with genuine words and readings` | pass |
| exam kanji priorities use actual wrong answers | test | app.test.mjs:1107 | core/words/KanjiJourney.kt | core-test/words/KanjiTest.kt `exam mistakes put tested characters first and a later right answer supersedes them` | pass |
| exam kanji links contain only bounded characters from the question and correct response | test | app.test.mjs:1131 | core/words/KanjiIndex.kt | core-test/words/KanjiTest.kt (closest) | pass (whole suite) |
| kanji bank includes every island | test | app.test.mjs:1160 | core/words/KanjiBank.kt | core-test/words/KanjiTest.kt `the bank holds every island, vocabulary and exam character with genuine words and readings` | pass |
| one character unlocks app-wide only after both checks | test | app.test.mjs:1184 | core/words/KanjiJourney.kt | core-test/words/KanjiTest.kt `a character unlocks only after both checks and reviews need a different day` | pass |
| learned writing keeps unknown compounds intact | test | app.test.mjs:1211 | core/words/KanjiWriting.kt | core-test/words/KanjiWritingTest.kt `learned writing keeps unknown compounds in kana and respects furigana` | pass |
| missed kanji open real usage | test | app.test.mjs:1232 | core/words/KanjiJourney.kt | core-test/words/KanjiTest.kt `a missed check in a set can come back later and retry from the completion screen` (closest) | pass |
| kanji study saves a small set | test | app.test.mjs:1250 | core/words/KanjiJourney.kt | core-test/words/KanjiTest.kt `the active set takes precedence and corrected reviews stay due today` (closest) | pass |
| a learned character follows the chosen line into Walk | test | app.test.mjs:1268 | core/words/KanjiWriting.kt | core-test/words/KanjiWritingTest.kt `every course line aligns and keeps its reading in all-kanji mode` (closest) | pass |
| the active kanji set takes precedence over recommendations | test | app.test.mjs:1288 | core/words/KanjiJourney.kt | core-test/words/KanjiTest.kt `the active set takes precedence and corrected reviews stay due today` | pass |
| exam explanations switch between Japanese readings and English only after answering or in results | test | app.test.mjs:1300 | core/exams/ExamCentre.kt | core-test/exams/ExamCentreTest.kt `explanations split into Japanese readings and English` | pass |
| new player models twice in bilingual Listen and gives Shadow no turn gaps | test | app.test.mjs:1318 | core/walk/ClipPlanner.kt | core-test/walk/PlayerCasesTest.kt `allNineGoldenSequencesMatchExactly` | pass |
| an old paused shadow session becomes Repeat | test | app.test.mjs:1336 | core/walk/WalkSettings.kt | core-test/backup/BackupTest.kt `walkBookmarkAndShadowMigration` | pass |
| guided bilingual practice waits for the learner and bookmarks only after the answer | test | app.test.mjs:1342 | core/playback/LessonEngine.kt | core-test/walk/PlayerCasesTest.kt `guidedExampleFromTheBriefPlaysJapaneseEnglishAnswerJapanese` | pass |
| Japanese-first prepared tracks wait for the English translation before advancing | test | app.test.mjs:1360 | core/walk/ClipPlanner.kt | core-test/walk/PlayerCasesTest.kt (closest) | pass (whole suite) |

## Native tests with no web counterpart (IMPROVED or Android-only)

| Native test | Rule | Result |
|---|---|---|
| core-test/playback/LessonEngineTest.kt `delayedSynthesisIsReportedAsUnderrunAndThenContinues`, `corruptAudioIsRetriedThenSucceeds`, `missingJapaneseVoiceExplainsAndRetryResumesAtTheSamePlace`, `sleepTimerEndOfIslandPausesAtTheBoundary` | Screen-off playback robustness and sleep timer | pass |
| core-test/providers/ProviderErrorsTest.kt (rate limit, bad key, cleartext, oversize) | Cloud provider failure handling | pass (whole suite) |
| core-test/providers/LocalVoiceServerTest.kt `onlyLoopbackAddressesAreAccepted` | Local server safety | pass |
| android-test/MigrationTest.kt, android-test/BackupImportTest.kt | Room migration, import preview, rollback | pass (whole suite) |
| core-test/words/ScheduleEdgesTest.kt | DST, midnight and leap-day review intervals | pass (whole suite) |
| core-test/session/ShortsReviewRulesTest.kt | Native addition (shorts review, December 2026): speaking breaks, answer timer and "said at once", question and answer pairs, repeat-until-clean rounds, practice minutes and the minutes goal | pass (whole suite) |
| core-test/playback/LessonEngineTest.kt `speakingBreakPlaysAfterTheLineWithoutHoldingBackItsCredit` | A speaking break never credits a line and does not delay the bookmark | pass |
| core-test/progress/ListeningLogTest.kt | Native addition: native-listening log (validation, backup round trip, trend) and the daily reminder time, including a daylight-saving gap | pass (whole suite) |
| core-test/words/StickyWordsTest.kt | Native addition: word-drill misses, sticky-word memory-hook suggestions, backup round trip | pass (whole suite) |
| core-test/ai/OwnListTest.kt | Native addition: AI list translation in batches of 20, topic questions, question and answer lines, "Add all corrections" island (mock server only) | pass (whole suite) |

## Missing in native

Changed since the first draft: the course journey, the Island lesson extras (stage picker, Study, Patterns, stories, focus mode, `two-story` and `short-listening-check` entries), the AI Coach and Lab, the microphone check and studio transcription, the `spacing`, `listeningStage`, `deckFocus` and `sessionSize` settings, the dictionary course links, the kanji-from-exam-mistakes entries and the Progress cards were implemented natively and re-checked by grep. Their rows now name the native files and tests. No web feature in this table is still without a native destination. What remains is missing native tests, listed below. Each item still has a native destination but no matching native test was found by name.

- `test-english` (app.js:632): English sample on VoicesScreen.kt; no test.
- `clear-cache` (app.js:632): app/tts/ClipCache.kt; no test.
- Island picker popover, `token-english`, `replay`, `focus` (app.js:465, 468, 604, 606-624): IslandsScreen.kt and IslandScreen.kt; no test (focus mode has no test of its own). `tab` now has one: `AppUiTest.reselectingIslandsTabReturnsToTheMap`.
- `record` and `my-voice` (app.js:539, journey.js:248): RecordPanel.kt and CourseRecorder.kt; recording is not covered by a test.
- Record panel and island art (app.js:468, art.js): RecordPanel.kt and IslandArt.kt; no test (only the atlas `suggest` rule has one).
- `course-map` and `course-words` (dictionary.js:99): the buttons exist on DictionaryScreen.kt; only core course rules are tested, not the navigation.
- Settings `romaji`, `autoAudio`, `dark`, `practiceRound`, `levelFilter`: native settings exist; no test.
- Accessibility rows (live region for player errors, stage picker semantics): no TalkBack or semantics test.
- Web tests with no native case: app.test.mjs:547-554 (grammar and follow-kana prompts), :696 (single-blank grammar prompts), :850 (leaving a walk opens the same line in practice), :1052 and :1070 (English on island lines and after answers).
- Instrumented tests: `AppUiTest.everyMoreDestinationOpensAndReturns` opens every More destination (including Course journey, Coach and Lab) and returns. It checks that each screen opens. Actions inside the builder and Exam centre are tested by `ProductFlowTest`, and the Lab topic form and Coach feedback by `AiFlowTest` against a mock Gemini server. Actions inside the course journey, the Lab transcript primer and sound hooks, and Coach conversation mode are not tested through the screens.

## What could not be determined

- Whether the native Android UI hides additional web actions behind composables not named by grep. Rows without a name match are marked "no native test" rather than MISSING. `course-active` and `course-date` were not found as handler names; they appear only as `CourseState` memory fields.
- app.js is minified-style; the 150 or so `data-action` names come from grep of `data-action="..."` plus the template helpers in journey.js, exam.js, kanji.js and dictionary.js. The `course-*` and `kanji-*` sub-names were extracted by regex and may omit or add a name.
- Test results: rows marked `pass` were checked by script against the JUnit XML of the final run (see Legend and `docs/TEST-RESULTS.md`). The website tests were run separately: `node --test` in a copy of `web/` gave 113 pass, 0 fail, and 122 pass, 0 fail after the island pack change.
- Four app.test.mjs case names (lines 547-554, 917, 1052, 1084) are truncated in the grep output; their row labels are inferred from the nearest assertion line.
- Mappings marked "closest" were matched by test name and rule. The assertions inside each native test were not compared line by line with the web test, so a `pass` on such a row shows the native test passed. It does not show exact behavioural equivalence.
- Not verified: the TalkBack semantics of `StagePicker`, and whether the mic check and transcription work on a device without a speech recogniser (only the unsupported-recogniser wording exists in SpeechRules.kt).
