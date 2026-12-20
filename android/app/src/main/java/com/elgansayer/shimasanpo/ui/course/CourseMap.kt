package com.elgansayer.shimasanpo.ui.course

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.course.Act
import com.elgansayer.shimasanpo.core.course.Course
import com.elgansayer.shimasanpo.core.course.CourseBook
import com.elgansayer.shimasanpo.core.course.CourseUnit
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.IslandArtwork
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.islandColor
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.words.Expandable
import com.elgansayer.shimasanpo.ui.words.WordsData
import java.text.NumberFormat
import java.util.Locale

private val UK = NumberFormat.getIntegerInstance(Locale.UK)
internal fun count(n: Int): String = UK.format(n)

/** app.js:167 `walkLaunch(sid, caption)`: start the island player at a line. */
@Composable
internal fun WalkButton(ctl: CourseController, lineId: String?, caption: String, primary: Boolean = false, modifier: Modifier = Modifier) {
    lineId ?: return
    val line = ctl.book.sentence(lineId)
    val u = ctl.book.unit(line?.islandId)
    val label = if (u != null) "$caption · ${u.name} · Line ${ctl.book.lines(u).indexOfFirst { it.id == lineId } + 1}" else caption
    ActButton(Act(caption, "walk", lineId, primary), ctl, icon = Icons.Filled.Headphones, description = label, modifier = modifier)
}

/** journey.js:117 `skipButton(u)`. */
@Composable
internal fun SkipButton(ctl: CourseController, c: Course, id: String, name: String, compact: Boolean = false, modifier: Modifier = Modifier) {
    val (act, label) = ctl.journey.skipAct(c, id, name, compact)
    ActButton(act, ctl, description = label, modifier = modifier)
}

/** journey.js:176 `map()`: the island map for the chosen level. */
internal fun LazyListScope.mapView(ctl: CourseController, s: UserState, c: Course, writer: Writer, day: String) {
    val book = ctl.book
    val j = ctl.journey
    val l = c.level
    val i = book.levels.indexOf(l).coerceAtLeast(0)
    val list = book.group(l)
    val u = j.next(c)
    val passed = list.count { c.passed[it.id] != null }
    val skipped = list.count { j.retired(c, it.id) && c.passed[it.id] == null }
    val due = j.reviews(s, c, day)
    val pending = c.quiz?.takeIf { !j.finished(it) }

    block("head") {
        PageHeading("Your islands")
        ActionGrid { cell ->
            SecondaryButton("Learn kanji", { ctl.act("kanji-open") }, cell)
            ActButton(Act("Find my level", "start", "N5"), ctl, modifier = cell)
        }
        WalkResume(ctl, s, c)
    }
    item("levels") { LevelsBar(ctl, c) }
    item("destination") {
        Card(highlighted = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Eyebrow("$l · " + if (u != null) "Island ${u.number} of ${list.size}" else "Checkpoint")
                    Heading(u?.name ?: "You’ve covered the $l islands")
                }
                if (list.isNotEmpty()) IslandArtwork(islandColor(list[0].color, l), l, Modifier.size(width = 110.dp, height = 72.dp))
            }
            Para(if (u != null) writer.plain(u.description) else "Try a new set of six questions in vocabulary, listening and reading.")
            if (u != null) {
                ActButton(Act(if (j.reached(s, c, u) > 0 || c.unit == u.id) "Continue island" else "Start island", "open", u.id, true), ctl, modifier = Modifier.fillMaxWidth())
                ActionGrid { cell ->
                    WalkButton(ctl, j.firstFor(s, c, u.id, book.lines(u)), "Play from here", modifier = cell)
                    SkipButton(ctl, c, u.id, u.name, modifier = cell)
                }
            } else {
                ActButton(Act("Take the checkpoint", "final", l, true), ctl, modifier = Modifier.fillMaxWidth())
                if (i < book.levels.size - 1) ActButton(Act("Explore ${book.levels[i + 1]}", "level", book.levels[i + 1]), ctl, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    if (pending != null) block("pending") {
        Text("In progress · ${j.pendingLabel(pending)}", style = MaterialTheme.typography.bodyLarge, color = Ri.c.textPrimary)
        ActButton(Act("Resume check", "resume"), ctl, modifier = Modifier.fillMaxWidth())
    }
    item("status") {
        Card {
            val listens = list.sumOf { j.heard(s, it) }
            Para("$passed passed · $skipped skipped · ${list.size - passed - skipped} to go")
            Small("${count(listens)} / ${count(list.size * 15)} $l lines heard")
            Small("${s.activity[day]?.ids?.size ?: 0} / ${s.settingNumber("dailyGoal").toInt()} sentences today")
            if (due.isEmpty()) Small("No reviews due")
            ActionGrid { cell ->
                ActButton(Act("Kana guide · ${c.kanaRows.size}/${book.syllabary.size}", "kana"), ctl, modifier = cell)
                if (due.isNotEmpty()) ActButton(Act(if (due.size == 1) "Review 1 due sentence" else "Review ${minOf(5, due.size)} of ${due.size} due", "review"), ctl, icon = Icons.Filled.Repeat, modifier = cell)
            }
        }
    }
    j.daily(c, day)?.let { d ->
        item("daily") {
            Card {
                Eyebrow(d.kicker)
                Heading(d.unit.name)
                Para(d.text)
                ActGroup(listOfNotNull(d.action, if (d.needs) Act("Try check", "unit", d.unit.id) else null), ctl)
            }
        }
    }
    block("links") {
        ActionGrid { cell ->
            ActButton(Act("Grammar guide", "grammar"), ctl, modifier = cell)
            SecondaryButton("Vocabulary", { ctl.act("wordlist-open") }, cell)
            ActButton(Act("Sentence search", "words"), ctl, modifier = cell)
            SecondaryButton("Exam centre", { ctl.act("exam-home") }, cell)
            ActButton(Act("Try checkpoint", "final", l), ctl, modifier = cell)
        }
    }
    personal(ctl, s, c, l)
    item("paths") { Card { Paths(ctl, c) } }
    item("inside") {
        Card {
            // The word list is read once the word data has loaded off the main thread.
            val ready by ctl.model.ready.collectAsState()
            val content = ready?.content
            val vocab = content?.takeIf { WordsData.peek(it) != null }?.words?.count { it.level == l && !it.extra }
            Expandable("Inside $l · ${list.size} islands" + (vocab?.let { " · ${count(it)} vocabulary entries" } ?: ""), false) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    Para("${count(list.size * 15)} study lines, ${count(list.size * 4)} comprehension prompts and ${list.size} grammar checks, plus five timed papers. Twelve story islands link the practice sets at this level.")
                    Para("Try the examples, personalise one, then close the script and answer the follow-up. Return for the next review to see what stuck. You can skip familiar language at any time.")
                    Para("These are independent study bands. Story continuations and pattern variations share familiar situations. The course measures practice and recall, and does not certify JLPT readiness.")
                }
            }
        }
    }
    block("route-intro") {
        Heading("$l · ${CourseBook.STAGES.getOrElse(i) { "" }}")
        Para(CourseBook.GOALS.getOrElse(i) { "" }, muted = true)
    }
    atlasList(ctl, s, c, writer, "map", day)
    item("final") {
        Card {
            Heading("$l checkpoint")
            Para(c.scores[l]?.let { "Latest result · ${it.correct}/6 on ${it.date}" } ?: "Six questions on new material", muted = true)
            ActButton(Act("Take the checkpoint", "final", l), ctl, modifier = Modifier.fillMaxWidth())
        }
    }
    val away = list.filter { j.retired(c, it.id) }
    if (away.isNotEmpty()) item("away") {
        Card {
            Expandable("Skipped islands · ${away.size}", false) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                    for (x in away) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        Text(x.name, Modifier.weight(1f), color = Ri.c.textPrimary, style = MaterialTheme.typography.titleSmall)
                        SkipButton(ctl, c, x.id, x.name)
                    }
                }
            }
        }
    }
    item("help") { Card { HowTo() } }
}

/** app.js:173 `walkResume()`: the player bookmark. */
@Composable
private fun WalkResume(ctl: CourseController, s: UserState, c: Course) {
    val id = s.walk.id ?: return
    if (s.walk.done) return
    val line: Sentence = ctl.book.sentence(id) ?: s.sentences.firstOrNull { it.id == id } ?: return
    val island = ctl.book.unit(line.islandId)?.island ?: s.islands.firstOrNull { it.id == line.islandId }
        ?: ctl.book.legacyIslands.firstOrNull { it.id == line.islandId } ?: return
    val lines = ctl.book.builtinLines(island.id).ifEmpty { s.sentences.filter { it.islandId == island.id } }
    val title = if (ctl.journey.retired(c, island.id) || ctl.journey.parked(s, id)) "Continue past skipped material"
    else "${island.level} · ${island.name} · Line ${lines.indexOfFirst { it.id == id } + 1}"
    Small(title)
    SecondaryButton("Resume audio", { ctl.act("walk", id) }, Modifier.fillMaxWidth(), icon = Icons.Filled.Headphones)
}

/** journey.js:236 `personal(l)`: the learner's own islands at this level. */
private fun LazyListScope.personal(ctl: CourseController, s: UserState, c: Course, l: String) {
    val own = s.islands.filter { it.level == l && !ctl.journey.retired(c, it.id) }
    if (own.isEmpty()) return
    item("personal") {
        Card {
            Expandable("My $l islands · ${own.size}", own.size < 4) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    for (x in own) {
                        val root = ctl.book.unit(c.links[x.id])
                        Text(x.name, style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
                        if (root != null) Small("From ${root.name}")
                        ActionGrid { cell ->
                            SecondaryButton("Practise", { ctl.act("choose-island", x.id) }, cell.semantics { contentDescription = "Practise · ${x.name}" })
                            val lines = s.sentences.filter { it.islandId == x.id }
                            WalkButton(ctl, ctl.journey.firstFor(s, c, x.id, lines), "Player", modifier = cell)
                            SkipButton(ctl, c, x.id, x.name, modifier = cell)
                        }
                    }
                }
            }
        }
    }
}

/** journey.js:131 `paths()`: one topic through all four levels. */
@Composable
private fun Paths(ctl: CourseController, c: Course) {
    Expandable("Follow a topic through all four levels", false) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
            Para("Stay with a familiar subject and try a harder conversation. Choose a level in any row. An undo symbol restores a skipped island.")
            for ((title, ids) in CourseBook.THEMES) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
                Buttons {
                    for (id in ids) {
                        val u: CourseUnit = ctl.book.unit(id) ?: continue
                        val away = ctl.journey.retired(c, id)
                        val icon = if (away) Icons.AutoMirrored.Filled.Undo else if (c.passed[id] != null) Icons.Filled.Check else null
                        ActButton(
                            Act(u.level, if (away) "skip" else "open", id), ctl, icon = icon,
                            description = (if (away) "Bring back " else "") + "${u.level} · ${u.name}" + if (!away && c.passed[id] != null) " · passed" else "",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HowTo() {
    Expandable("How to study with islands", false) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Para("Pick any level, or try three short questions per level to find a starting point. Two correct answers are enough to try the next band. You can change it at any time.")
            Para("Choose “Play from here” for continuous audio through N2. Switch between Listen, Repeat, Shadow and Recall as you go. The player skips islands and lines you set aside. Your listening bookmark is independent of your checks.")
            Para("Work in short groups of sentences. Read or listen, check the meaning, then try the same idea in two fresh situations. Answer both correctly to pass the island. You can read the listening text if needed. The result records that help.")
            Para("Use “I know this” to hide a whole island. Bring it back here. Individual lines you set aside remain in Progress. Use Review for older lines and ones you missed. Only listening checks on separate days can establish checked listening knowledge.")
            Para("These are practice bands. The short checkpoints cover a sample of skills and cannot predict an official JLPT result. For independent exam practice, use the official JLPT workbooks. Try more voices and longer texts with Irodori and NPO Tadoku’s graded books.")
        }
    }
}
