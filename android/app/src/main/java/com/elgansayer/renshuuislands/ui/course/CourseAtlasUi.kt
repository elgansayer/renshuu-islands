package com.elgansayer.renshuuislands.ui.course

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.course.Act
import com.elgansayer.renshuuislands.core.course.AtlasFilter
import com.elgansayer.renshuuislands.core.course.Course
import com.elgansayer.renshuuislands.core.course.CourseAtlas
import com.elgansayer.renshuuislands.core.course.CourseUnit
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.core.words.JapaneseText
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri
import com.elgansayer.renshuuislands.ui.words.Expandable
import com.elgansayer.renshuuislands.ui.words.Pager
import com.elgansayer.renshuuislands.ui.words.Picker

private const val PAGE = 10

/** atlas.js:72 `tools()` and :83 `list()`: the searchable island list of the map and grammar guide. */
internal fun LazyListScope.atlasList(ctl: CourseController, s: UserState, c: Course, writer: Writer, view: String, day: String) {
    val ui = ctl.ui
    val f = ui.filter
    val items = ctl.atlas.filtered(s, c, view, f, day)
    val pages = maxOf(1, (items.size + PAGE - 1) / PAGE)
    val page = f.page.coerceIn(0, pages - 1)
    val visible = items.drop(page * PAGE).take(PAGE)
    val grammar = view == "grammar"
    val active = ctl.journey.next(c)
    block("atlas-tools") {
        OutlinedTextField(
            f.query, { ui.filter = f.copy(query = it.take(160), page = 0); ui.selected = emptySet() }, Modifier.fillMaxWidth(),
            label = { Text("Search") }, placeholder = { Text("Search all levels") }, singleLine = true,
        )
        if (view != "map") Picker("Level", listOf("all" to "All levels") + ctl.book.levels.map { it to it }, f.level, { ui.filter = f.copy(level = it, page = 0); ui.selected = emptySet() }, Modifier.fillMaxWidth())
        Picker("Topic", listOf("all" to "All topics") + ctl.atlas.topics.map { it to it }, f.topic, { ui.filter = f.copy(topic = it, page = 0); ui.selected = emptySet() }, Modifier.fillMaxWidth())
        Picker(
            "Progress",
            listOf("active" to "In rotation", "all" to "Everything", "due" to "Due for review", "grammar" to "Grammar set aside") + CourseAtlas.TAGS.map { it to it },
            f.status, { ui.filter = f.copy(status = it, page = 0); ui.selected = emptySet() }, Modifier.fillMaxWidth(),
        )
        Text("${count(items.size)} " + if (grammar) "grammar focuses" else "islands", style = MaterialTheme.typography.titleSmall, color = Ri.c.text)
        Buttons {
            if (ui.bulk) {
                SecondaryButton("Select page", { ui.selected = ui.selected + visible.map { it.id } })
                SecondaryButton("Select all ${items.size}", { ui.selected = ui.selected + items.map { it.id } })
                SecondaryButton("Cancel", { ui.bulk = false; ui.selected = emptySet() })
            } else SecondaryButton("Select islands", { ui.bulk = true; ui.selected = emptySet() })
            if (ui.bulk && ui.selected.isNotEmpty()) {
                com.elgansayer.renshuuislands.ui.PrimaryButton("I know these · ${ui.selected.size}", { ctl.bulk(ui.selected, skip = true) })
                if (ui.selected.any { ctl.journey.retired(c, it) }) SecondaryButton("Bring back", { ctl.bulk(ui.selected, skip = false) })
            }
            if (ui.lastSkipped.isNotEmpty()) SecondaryButton("Undo last group", { ctl.bulk(ui.lastSkipped, skip = false, undo = true) })
        }
        if (visible.isEmpty()) {
            Para("No islands match these filters.")
            SecondaryButton("Clear filters", { ui.filter = AtlasFilter() })
        }
    }
    for (u in visible) item("atlas-${u.id}") { AtlasRow(ctl, s, c, u, writer, grammar, u == active) }
    if (pages > 1) block("atlas-pager") { Pager(page, pages, { ui.filter = f.copy(page = it) }, select = true) }
}

@Composable
private fun AtlasRow(ctl: CourseController, s: UserState, c: Course, u: CourseUnit, writer: Writer, grammar: Boolean, current: Boolean) {
    val t = Ri.c
    val j = ctl.journey
    val ui = ctl.ui
    val picked = u.id in ui.selected
    val lines = ctl.book.lines(u)
    val focus = writer.plain(u.grammar.ifEmpty { u.focusTitle })
    val heard = lines.count { (s.progress.records[it.id]?.listens ?: 0) > 0 }
    val hasGrammar = u.id in c.grammar
    val due = j.reviewDue(c, u, ctl.model.today())
    Column(Wide, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val open = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        val shape = RoundedCornerShape(14.dp)
        val fill = if (current || picked) t.panelSoft else t.panel
        val edge = BorderStroke(1.dp, if (current || picked) t.accent else t.border)
        val body: @Composable () -> Unit = {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                when {
                    ui.bulk -> Checkbox(picked, onCheckedChange = null)
                    c.passed[u.id] != null -> Icon(Icons.Filled.Check, null, tint = t.accent)
                    else -> Text("${u.number}", style = MaterialTheme.typography.titleMedium, color = t.faint)
                }
                Column(Modifier.padding(start = 12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Small("${u.level} · ${u.topic} · ${j.evidence(s, c, u)}" + if (due) " · Review due" else "")
                    Text(u.name, style = MaterialTheme.typography.titleSmall, color = t.text)
                    if (grammar) {
                        Text(focus, style = MaterialTheme.typography.titleMedium, color = t.accent)
                        Para(writer.plain(u.focusExplain))
                    } else Para(writer.plain(u.description))
                    Small(
                        "${j.reached(s, c, u)} / 15 lines · $heard heard · " +
                            (if (hasGrammar) "Grammar set aside" else if (grammar) "Grammar practice" else focus) + if (current) " · Up next" else "",
                    )
                }
            }
        }
        // Selecting islands is a checkbox list; otherwise each row opens its island.
        if (ui.bulk) Surface(open.toggleable(picked, role = Role.Checkbox) { on -> ui.selected = if (on) ui.selected + u.id else ui.selected - u.id }, shape = shape, color = fill, border = edge) { body() }
        else Surface(onClick = { ctl.act("open", u.id) }, modifier = open, shape = shape, color = fill, border = edge) { body() }
        if (!ui.bulk) Buttons {
            if (grammar) ActButton(Act(if (hasGrammar) "Restore grammar" else "I know this grammar", "grammar-known", u.id), ctl, description = (if (hasGrammar) "Restore grammar" else "I know this grammar") + " · ${u.name}")
            else {
                if (!j.retired(c, u.id)) WalkButton(ctl, lines.firstOrNull()?.id, "Walk")
                SkipButton(ctl, c, u.id, u.name, compact = true)
            }
        }
        if (grammar) {
            val ex = lines.getOrNull(u.focusIndex)
            if (ex != null) Expandable("Example & audio · ${u.name}", false) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    JpLine(writer, ex.ttsText, writer.kana(ex), MaterialTheme.typography.titleLarge)
                    Para(ex.ttsText)
                    Para(ex.english, muted = true)
                    Buttons {
                        ActButton(Act("Listen", "sample", ex.id), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp)
                        ActButton(Act("Check grammar", "grammar-test", u.id), ctl)
                        ActButton(Act("Study island", "open", u.id), ctl)
                    }
                }
            }
        }
    }
}

/** atlas.js:139 `reference()` for the grammar guide. */
internal fun LazyListScope.grammarView(ctl: CourseController, s: UserState, c: Course, writer: Writer, day: String) {
    block("grammar-head") {
        PageHeading("Grammar guide")
        Para("Look up a form, see it in a sentence or jump into its island. Set aside grammar separately from the listening and reading tasks.")
        Buttons { Spelling(ctl, c) }
    }
    atlasList(ctl, s, c, writer, "grammar", day)
}

/** journey.js:222 `spelling()`: "Show all here" toggles kanji in the course only. */
@Composable
internal fun Spelling(ctl: CourseController, c: Course) {
    ActButton(Act(if (c.kanji) "Use my writing setting" else "Show all here", "kanji"), ctl, selected = c.kanji)
}

/** English for a line (`listen-english`): no listening credit. */
@Composable
internal fun EnglishButton(ctl: CourseController, s: Sentence, label: String = "English") {
    SecondaryButton(label, { ctl.listen("en:${s.id}", listOf(Say(s.english, Lang.EN))) }, icon = Icons.AutoMirrored.Filled.VolumeUp)
}

/** atlas.js:124 `words()`: search course lines by word, sound or meaning. */
internal fun LazyListScope.wordsView(ctl: CourseController, s: UserState, c: Course, writer: Writer) {
    val ui = ctl.ui
    val level = ui.lexLevel.ifEmpty { c.level }
    val pool = ctl.atlas.lines(c, level, ui.lexQuery)
    val pages = maxOf(1, (pool.size + 7) / 8)
    val page = ui.lexPage.coerceIn(0, pages - 1)
    val set = pool.drop(page * 8).take(8)
    block("words-head") {
        PageHeading("Words & kanji")
        Para("Search the course for a word, sound or meaning. Discover how it changes across sentences. Counts show what appears in the text.")
        OutlinedTextField(ui.lexQuery, { ui.lexQuery = it.take(160); ui.lexPage = 0 }, Modifier.fillMaxWidth(), label = { Text("Search") }, placeholder = { Text("Search all levels") }, singleLine = true)
        Picker("Level", listOf("all" to "All levels") + ctl.book.levels.map { it to it }, level, { ui.lexLevel = it; ui.lexPage = 0 }, Modifier.fillMaxWidth())
        Buttons { Spelling(ctl, c) }
        Text("${count(pool.size)} lines · ${ctl.atlas.kanjiCount(pool)} different kanji in context", style = MaterialTheme.typography.titleSmall, color = Ri.c.text)
        if (set.isEmpty()) Para("No matching lines. Try part of a word or a different level.")
    }
    for (line in set) item("line-${line.id}") {
        Card {
            Small("${line.level} · ${ctl.book.unit(line.islandId)?.name ?: ""}")
            JpLine(writer, line.ttsText, writer.kana(line), MaterialTheme.typography.titleLarge)
            Expandable("Reading & meaning", false) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Para(if (c.kanji) writer.kana(line) else line.ttsText)
                    Para(line.english, muted = true)
                }
            }
            Buttons {
                ActButton(Act("Japanese", "sample", line.id), ctl, icon = Icons.AutoMirrored.Filled.VolumeUp)
                EnglishButton(ctl, line)
                if (JapaneseText.hasHan(line.ttsText)) SecondaryButton("Kanji in this line", { ctl.act("kanji-open") })
                ActButton(Act("Open island", "open", line.islandId), ctl)
                val parked = ctl.journey.parked(s, line.id)
                ActButton(Act(if (parked) "Bring back" else "I know this", "park", line.id), ctl)
            }
        }
    }
    if (pages > 1) block("words-pager") { Pager(page, pages, { ui.lexPage = it }) }
}

@Composable
internal fun Gap() = androidx.compose.foundation.layout.Spacer(Modifier.width(4.dp))
