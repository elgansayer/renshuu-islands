# Course and assessment

## Learner journey

The island map is the course. Every lesson, from the first N5 introduction to the last N2 conversation, opens as an island with its own player, grammar, vocabulary, speaking task and checks. The first twelve story IDs and the first six sentence IDs in each original story at each level remain stable. A saved check from the previous version resumes as the original context check. A new island check uses two separate situations and schedules a later review.

| Practice band | Islands | Study lines | Separate comprehension prompts | Vocabulary entries | Paper length |
| --- | ---: | ---: | ---: | ---: | ---: |
| N5 | 80 | 1,200 | 320 | 1,001 | 67 items |
| N4 | 120 | 1,800 | 480 | 1,046 | 85 items |
| N3 | 180 | 2,700 | 720 | 1,900 | 101 items |
| N2 | 240 | 3,600 | 960 | 1,655 | 101 items |

Each island also has one grammar completion with an explanation, one reverse meaning check, a speaking task and a follow-up. The 48 longer story islands preserve their old context checks as an extra challenge. The material uses carefully paired topic vocabulary, productive grammatical frames and original dialogue. Repeated situations give learners opportunities to practise a change of meaning. A count of different written sentences does not measure independent concepts.

## Walking with the islands

Choose **Play from here** on the map or in an island. The player plays every remaining study line in order, crossing island and level boundaries. The two-line daily target never stops a walk. Limit playback to the current island or level in **Play through**. You can include personal islands after their source island or at the end of their level. The vocabulary reference and test questions remain available for separate practice.

In **Listen**, choose **Guided bilingual practice** to hear Japanese, hear its English meaning, try saying the Japanese yourself and check against the spoken answer. The gap between plays defaults to two seconds. The separate answer window defaults to five seconds. You can also listen in either language alone or hear both languages in either order.

**Repeat** leaves silence for copying the model. **Shadow** lets you speak along with each replay. Set **Gap between plays** to **No gap** for continuous shadowing. **Recall** starts with English so you have to retrieve the Japanese without hearing it first.

The bookmark advances after the last clip of a line. English-only playback saves your place without awarding Japanese listening credit. A pause in the middle of a line leaves it ready to restart.

Device speech can stop if a phone locks. Use **Keep screen on** for a continuous walk, or prepare a screen-off track using a connected voice. Each prepared track includes up to 30 lines within the 15-minute audio limit. Prepare another track from your bookmark for the next stretch. Playback of a downloaded file in an external app cannot update the bookmark.

## Kanji in the islands

Choose **Learn kanji** on the island map for a set of up to five. Due reviews come first, followed by characters from recent exam mistakes and new material. Each island and sentence also links to its own characters. **Where it appears** links back to the matching line. Some characters occur only in vocabulary or mock papers. The index covers 1,487 kanji and the iteration mark 々. The 115 starter characters and level groups are teaching choices.

**Learned kanji** starts with kana. Pass a word reading and spelling check, or use **I know this kanji** to unlock a character. A compound such as 今日 stays in kana until both characters are available. Keep furigana on to see its reading きょう. **Kana only** and **All kanji** change display without altering progress. Character study, the spelling reference and questions that test the original writing preserve the spelling. Personal lines need both a written form and a matching kana reading for progressive display.

A first successful check schedules review tomorrow. Checks on later days extend the interval to 3, 7, 14, 30 and 60 days. Marking a character known schedules a check in 7 days. A missed check brings the character back for study. The progress screen counts manual marks separately from success on different days.

The official [N5](https://www.jlpt.jp/e/guideline/pdf/n5_e_revised.pdf) and [N4](https://www.jlpt.jp/e/guideline/pdf/n4_e_revised.pdf) question outlines include kanji reading and spelling. Mock papers preserve their written questions regardless of the study preference. In practice, answer the reading or spelling question before accessing its audio and character links. Timed papers keep these aids for the results. The kanji collection uses the last five attempts per level and current untimed answers. A later correct answer supersedes the previous mistake for that question. Other characters from a missed passage are available for context.

## Evidence

- Learners can park individual words, sentences or grammar points. They can also select several islands and set them aside together. The course separates passes, self-reported knowledge and practice with support.
- Independent listening needs a completed clip. The option to read the script records help in the course. Vocabulary exercises keep separate histories for sound, reading and meaning.
- An independent island pass and another successful check on a later day provide retention evidence. Reviews include an additional grammar problem. The intervals are a product heuristic. Repeating a question on the same day cannot demonstrate delayed retention.
- Retellings and follow-up answers use self-assessment. A microphone take is temporary. The app does not assign a pronunciation grade.
- Exam history records raw accuracy by skill, unanswered items and the questions missed. A learner can practise those items and open related islands. Short diagnostics rotate through the same forms and adapt the skill mix to earlier performance.

## Exam sources and limits

The papers use the [published section timings](https://www.jlpt.jp/e/guideline/testsections.html) and draw on the [official question formats](https://www.jlpt.jp/e/samples/forlearners.html). There are five original forms per level. Each section has a wall-clock deadline saved with the attempt. Listening uses a selected synthesized voice, a single completed playback per item in timed mode, text choices and self-paced starts. Some questions use textual scenarios in place of illustrations. Parallel forms may share passages, frames and vocabulary. All practice, diagnostic and mock modes share the same paper bank.

The [official JLPT practice workbooks](https://www.jlpt.jp/e/samples/sampleindex.html) supply an independent reference with original recordings. The app does not reproduce official scaled scores, guarantee a pass, or certify exhaustive coverage. Independent Japanese-language and learner validation would be needed to establish those outcomes.

## Maintenance

Run `node build.mjs` and `node --test tests/*.test.mjs` from the project root. The build emits one self-contained static page. Course authors can extend the modules in `src/curriculum`. Keep IDs stable and align the written, kana and English segments. Each additional unit needs fifteen teaching lines, four reserved examples, its own grammar contrast, and a follow-up. Update the count and uniqueness assertions when intentionally changing the route.

Progress stays in the browser on the current origin. Progress includes a JSON export and restore. Sparse saves retain previous account-free data while leaving unused study records out of the stored JSON. Rebuilding the page does not migrate a learner between devices.
