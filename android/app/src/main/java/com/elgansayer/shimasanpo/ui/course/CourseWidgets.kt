package com.elgansayer.shimasanpo.ui.course

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.course.Act
import com.elgansayer.shimasanpo.core.course.Course
import com.elgansayer.shimasanpo.core.course.CourseBook
import com.elgansayer.shimasanpo.core.course.ReadingGuide
import com.elgansayer.shimasanpo.core.words.JapaneseText
import com.elgansayer.shimasanpo.core.words.KanjiBank
import com.elgansayer.shimasanpo.core.words.KanjiWriting
import com.elgansayer.shimasanpo.core.words.Piece
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.Meter
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.words.RubyText
import com.elgansayer.shimasanpo.ui.words.WordsData
import com.elgansayer.shimasanpo.ui.words.rememberWordsData

/** Readable measure on tablets and in landscape; full width on phones. */
internal val Wide = Modifier.widthIn(max = 760.dp).fillMaxWidth()

/**
 * How Japanese is written in the course: `ui.writing` (kana first, learned kanji with furigana,
 * or everything with "Show all here"), `plain` (the reading guide for prose) and `kana(s)`.
 */
@Stable
internal class Writer(private val data: WordsData?, private val bank: KanjiBank, val showAll: Boolean, val spacing: Boolean) {
    fun pieces(written: String, reading: String): List<Piece> =
        data?.writing?.render(written, reading, bank, showAll, spacing)
            ?: listOf(Piece(if (showAll || reading.isEmpty()) written else KanjiWriting.kana(reading, spacing)))

    fun text(written: String, reading: String): String = pieces(written, reading).joinToString("") { it.text }

    /** journey.js:10 `plain`: grammar labels and explanations in kana unless "Show all here" is on. */
    fun plain(v: String): String = if (showAll) v else ReadingGuide.apply(v)

    /** app.js:44 `kana(s)` with the learner's word-spacing setting. */
    fun kana(s: Sentence): String = if (spacing) s.kana else s.kana.filterNot(JapaneseText::isSpace)
}

@Composable
internal fun rememberWriter(model: AppModel, s: UserState, c: Course): Writer {
    val data = rememberWordsData(model)
    val spacing = s.settingBool("spacing")
    return remember(data, s.kanji, c.kanji, spacing) { Writer(data, KanjiBank.from(s.kanji), c.kanji, spacing) }
}

/**
 * journey.js:219 `displayText(reading, written)`. Lines in lists and practice prompts use
 * `Ri.jp.body`; the line being studied passes `Ri.jp.hero`. Both follow the Japanese text size.
 */
@Composable
internal fun JpLine(writer: Writer, written: String, reading: String, style: TextStyle = Ri.jp.body) {
    if (written.isEmpty() && reading.isEmpty()) return
    RubyText(writer.pieces(written, reading), style)
}

/** journey.js:94 `action(label, name, id)`: a primary or secondary course button. */
@Composable
internal fun ActButton(
    act: Act, ctl: CourseController, modifier: Modifier = Modifier, enabled: Boolean = true, selected: Boolean = false,
    icon: ImageVector? = null, description: String? = null, label: String = act.label,
) {
    val m = if (description != null) modifier.semantics { contentDescription = description } else modifier
    if (act.primary) PrimaryButton(label, { ctl.act(act.name, act.id) }, m, icon = icon, enabled = enabled)
    else SecondaryButton(label, { ctl.act(act.name, act.id) }, m, icon = icon, enabled = enabled, selected = selected)
}

/** A few short actions that wrap onto as many rows as they need. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Buttons(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) { content() }
}

/** Above this font scale, two buttons side by side would squeeze their labels, so they stack. */
private const val GRID_MAX_FONT_SCALE = 1.3f

/**
 * A group of equal actions as a tidy grid: two equal-width buttons to a row, one to a row at a
 * large font scale. Each button takes [content]'s `cell` modifier; buttons in a row share a height,
 * and a button alone in its row spans it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActionGrid(modifier: Modifier = Modifier, content: @Composable FlowRowScope.(cell: Modifier) -> Unit) {
    val perRow = if (Ri.fontScale > GRID_MAX_FONT_SCALE) 1 else 2
    FlowRow(
        modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm),
        maxItemsInEachRow = perRow,
    ) { content(Modifier.weight(1f).fillMaxRowHeight()) }
}

/** [acts] with their hierarchy: the primary one full width, then the rest as an [ActionGrid]. */
@Composable
internal fun ActGroup(acts: List<Act>, ctl: CourseController) {
    val (lead, rest) = acts.partition { it.primary }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        for (act in lead) ActButton(act, ctl, modifier = Modifier.fillMaxWidth())
        if (rest.isNotEmpty()) ActionGrid { cell -> for (act in rest) ActButton(act, ctl, modifier = cell) }
    }
}

@Composable
internal fun Para(text: String, modifier: Modifier = Modifier, muted: Boolean = false) {
    if (text.isEmpty()) return
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = if (muted) Ri.c.textSecondary else Ri.c.textPrimary)
}

@Composable
internal fun Small(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
}

/** A content card on the readable measure. */
@Composable
internal fun Card(highlighted: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    RiCard(Wide, highlighted = highlighted, padding = Space.card) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.md), content = content)
    }
}

internal fun LazyListScope.block(key: String? = null, content: @Composable () -> Unit) = item(key) {
    Column(Wide, verticalArrangement = Arrangement.spacedBy(Space.sm)) { content() }
}

/** journey.js:216 `top(heading, caption)`: the page heading (the caption is in the top bar). */
@Composable
internal fun PageHeading(text: String) {
    Heading(text, style = MaterialTheme.typography.headlineSmall)
}

/**
 * journey.js:102 `levelsBar()`: one tile per level with covered islands; a single choice. The chosen
 * tile is filled, edged in the primary colour and ticked, so the choice never rests on colour alone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LevelsBar(ctl: CourseController, c: Course) {
    val t = Ri.c
    val book = ctl.book
    FlowRow(
        Wide.selectableGroup().semantics { contentDescription = "Island levels" },
        horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm),
        maxItemsInEachRow = 4,
    ) {
        book.levels.forEachIndexed { i, l ->
            val on = l == c.level
            val list = book.group(l)
            val n = list.count { ctl.journey.covered(c, it) }
            // Each level keeps its own colour (N5 green, N4 blue, ...); the chosen one is filled with it.
            val accent = t.level(l)
            val meta = if (on) t.textPrimary else t.textSecondary
            Column(
                Modifier.weight(1f).widthIn(min = 140.dp * Ri.fontScale).heightIn(min = 48.dp).fillMaxRowHeight()
                    .clip(Radius.md)
                    .background(if (on) accent.container else t.surface1)
                    .border(if (on) 2.dp else 1.dp, if (on) accent.fg else t.borderStrong, Radius.md)
                    .selectable(on, role = Role.RadioButton) { ctl.act("level", l) }
                    .padding(Space.md),
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(l, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = accent.fg)
                    if (on) Icon(Icons.Filled.Check, null, Modifier.size(20.dp), tint = accent.fg)
                }
                Text(CourseBook.STAGES.getOrElse(i) { "" }, style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
                Meter(if (list.isEmpty()) 0f else n.toFloat() / list.size, color = accent.fg)
                Text("$n / ${list.size}", style = MaterialTheme.typography.bodyMedium, color = meta)
            }
        }
    }
}

@Composable
internal fun Eyebrow(text: String) = Kicker(text)
