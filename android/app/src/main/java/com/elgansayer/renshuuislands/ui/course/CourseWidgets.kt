package com.elgansayer.renshuuislands.ui.course

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.backup.UserState
import com.elgansayer.renshuuislands.core.content.Sentence
import com.elgansayer.renshuuislands.core.course.Act
import com.elgansayer.renshuuislands.core.course.Course
import com.elgansayer.renshuuislands.core.course.CourseBook
import com.elgansayer.renshuuislands.core.course.ReadingGuide
import com.elgansayer.renshuuislands.core.words.JapaneseText
import com.elgansayer.renshuuislands.core.words.KanjiBank
import com.elgansayer.renshuuislands.core.words.KanjiWriting
import com.elgansayer.renshuuislands.core.words.Piece
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Kicker
import com.elgansayer.renshuuislands.ui.Meter
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.RiCard
import com.elgansayer.renshuuislands.ui.SecondaryButton
import com.elgansayer.renshuuislands.ui.theme.Ri
import com.elgansayer.renshuuislands.ui.words.RubyText
import com.elgansayer.renshuuislands.ui.words.WordsData
import com.elgansayer.renshuuislands.ui.words.rememberWordsData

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

/** journey.js:219 `displayText(reading, written)`. */
@Composable
internal fun JpLine(writer: Writer, written: String, reading: String, style: TextStyle = MaterialTheme.typography.headlineSmall) {
    if (written.isEmpty() && reading.isEmpty()) return
    RubyText(writer.pieces(written, reading), style)
}

/** journey.js:94 `action(label, name, id)`: a primary or secondary course button. */
@Composable
internal fun ActButton(
    act: Act, ctl: CourseController, enabled: Boolean = true, selected: Boolean = false,
    icon: ImageVector? = null, description: String? = null, label: String = act.label,
) {
    val m = if (description != null) Modifier.semantics { contentDescription = description } else Modifier
    if (act.primary) PrimaryButton(label, { ctl.act(act.name, act.id) }, m, icon = icon, enabled = enabled)
    else SecondaryButton(label, { ctl.act(act.name, act.id) }, m, icon = icon, enabled = enabled, selected = selected)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Buttons(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
internal fun Para(text: String, modifier: Modifier = Modifier, muted: Boolean = false) {
    if (text.isEmpty()) return
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = if (muted) Ri.c.muted else Ri.c.text)
}

@Composable
internal fun Small(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = Ri.c.muted)
}

/** A content card on the readable measure. */
@Composable
internal fun Card(highlighted: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    RiCard(Wide, highlighted = highlighted, padding = 18.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

internal fun LazyListScope.block(key: String? = null, content: @Composable () -> Unit) = item(key) {
    Column(Wide, verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** journey.js:216 `top(heading, caption)`: the page heading (the caption is in the top bar). */
@Composable
internal fun PageHeading(text: String) {
    Heading(text, style = MaterialTheme.typography.headlineSmall)
}

/** journey.js:102 `levelsBar()`: one tile per level with covered islands; a single choice. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LevelsBar(ctl: CourseController, c: Course) {
    val t = Ri.c
    val book = ctl.book
    FlowRow(
        Wide.selectableGroup().semantics { contentDescription = "Island levels" },
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 4,
    ) {
        book.levels.forEachIndexed { i, l ->
            val on = l == c.level
            val list = book.group(l)
            val n = list.count { ctl.journey.covered(c, it) }
            Column(
                Modifier.weight(1f).widthIn(min = 140.dp).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) t.panelSoft else t.panel)
                    .border(1.dp, if (on) t.accent else t.border, RoundedCornerShape(14.dp))
                    .selectable(on, role = Role.RadioButton) { ctl.act("level", l) }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(l, style = MaterialTheme.typography.titleMedium, color = if (on) t.accent else t.text)
                Text(CourseBook.STAGES.getOrElse(i) { "" }, style = MaterialTheme.typography.bodySmall, color = t.text)
                Meter(if (list.isEmpty()) 0f else n.toFloat() / list.size)
                Text("$n / ${list.size}", style = MaterialTheme.typography.labelMedium, color = t.muted)
            }
        }
    }
}

@Composable
internal fun Eyebrow(text: String) = Kicker(text)
