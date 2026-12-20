package com.elgansayer.renshuuislands.ui.words

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import com.elgansayer.renshuuislands.core.walk.Lang
import com.elgansayer.renshuuislands.core.words.JapaneseText
import com.elgansayer.renshuuislands.core.words.KanjiIndex
import com.elgansayer.renshuuislands.core.words.KanjiJourney
import com.elgansayer.renshuuislands.core.words.KanjiWriting
import com.elgansayer.renshuuislands.core.words.LineRef
import com.elgansayer.renshuuislands.core.words.Piece
import com.elgansayer.renshuuislands.core.words.VocabWord
import com.elgansayer.renshuuislands.core.words.Vocabulary
import com.elgansayer.renshuuislands.data.ContentStore
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.PreviewPlayer
import com.elgansayer.renshuuislands.ui.theme.Ri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

/** Word and character rules built from the bundled content (once per content database). */
internal class WordsData(val content: ContentStore) {
    val vocab: Vocabulary
    val kanji: KanjiIndex
    val journey: KanjiJourney
    val writing: KanjiWriting

    init {
        val rows = content.words.sortedBy { it.extra }
        val all = rows.map { VocabWord(it.level, it.written, it.reading, it.meaning) }
        val lines = content.courseIslands.flatMap { content.builtinLines(it.id) }
            .map { LineRef(it.id, it.islandId, it.level, it.ttsText, it.kana, it.english) }
        vocab = Vocabulary(all.filterIndexed { i, _ -> !rows[i].extra }, lines)
        kanji = KanjiIndex(content.characters, all, lines, content.papers, content.levels)
        journey = KanjiJourney(kanji)
        writing = KanjiWriting(all)
    }

    companion object {
        private var cached: WordsData? = null

        @Synchronized fun peek(content: ContentStore): WordsData? = cached?.takeIf { it.content === content }

        @Synchronized fun of(content: ContentStore): WordsData = peek(content) ?: WordsData(content).also { cached = it }
    }
}

/** The word data, built off the main thread; null while the content or the index is loading. */
@Composable
internal fun rememberWordsData(model: AppModel): WordsData? {
    val ready by model.ready.collectAsState()
    val content = ready?.content ?: return null
    val data by produceState(WordsData.peek(content), content) {
        if (value == null) value = withContext(Dispatchers.Default) { WordsData.of(content) }
    }
    return data
}

internal val JA = LocaleList("ja-JP")
private val UK = NumberFormat.getIntegerInstance(Locale.UK)
internal fun count(n: Int): String = UK.format(n)
internal fun plural(n: Int, one: String, many: String) = if (n == 1) one else many

/** Speaks Japanese [text] (a word's reading) or English with the on-device voice. */
internal fun AppModel.say(key: String, text: String, lang: Lang, onDone: ((Boolean) -> Unit)? = null) =
    preview.play(key, listOf(PreviewPlayer.Part(text, lang, null)), onDone)

/** Speaks a course line in Japanese or English. */
internal fun AppModel.sayLine(id: String, lang: Lang) {
    val s = ready.value?.content?.builtinSentence(id) ?: return
    preview.line(s, lang)
}

/** A line's kana as shown with the learner's word-spacing setting (`kana(s)`). */
internal fun shownKana(line: LineRef, spacing: Boolean) = if (spacing) line.kana else line.kana.filterNot(JapaneseText::isSpace)

@Composable
internal fun WordsTopBar(title: String, backLabel: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backLabel) }
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = Ri.c.text)
    }
}

@Composable
internal fun Loading() {
    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = "Loading" })
    }
}

/** Scrolls [list] to the top when [key] changes (not again after rotation). */
@Composable
internal fun ScrollTopOn(list: androidx.compose.foundation.lazy.LazyListState, key: String) {
    var seen by rememberSaveable { mutableStateOf(key) }
    androidx.compose.runtime.LaunchedEffect(key) { if (key != seen) { seen = key; list.scrollToItem(0) } }
}

/** Content column item width: full on phones, readable measure on tablets and in landscape. */
internal val Narrow = Modifier.widthIn(max = 760.dp).fillMaxWidth()

@Composable
internal fun Jp(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyLarge, color: Color = Ri.c.text, weight: FontWeight? = null) {
    Text(text, modifier, style = style.copy(localeList = JA), color = color, fontWeight = weight)
}

@Composable
internal fun Body(text: String, modifier: Modifier = Modifier, muted: Boolean = false) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = if (muted) Ri.c.muted else Ri.c.text)
}

@Composable
internal fun Small(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = Ri.c.muted)
}

/** A button with the speaker icon ("Japanese", "English", "Hear meaning"). */
@Composable
internal fun AudioButton(label: String, onClick: () -> Unit, primary: Boolean = false) {
    if (primary) com.elgansayer.renshuuislands.ui.PrimaryButton(label, onClick, icon = Icons.AutoMirrored.Filled.VolumeUp)
    else com.elgansayer.renshuuislands.ui.SecondaryButton(label, onClick, icon = Icons.AutoMirrored.Filled.VolumeUp)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Actions(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** A labelled drop-down select (the web `<select>`). */
@Composable
internal fun <T> Picker(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.first == selected }?.second ?: ""
    Box(modifier) {
        OutlinedButton(
            { open = true }, Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Ri.c.border),
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = Ri.c.muted)
                Text(current, style = MaterialTheme.typography.bodyLarge, color = Ri.c.text)
            }
            Icon(Icons.Filled.ArrowDropDown, null, tint = Ri.c.muted)
        }
        DropdownMenu(open, { open = false }) {
            for ((value, text) in options) {
                DropdownMenuItem(
                    text = { Text(text) }, onClick = { open = false; onSelect(value) },
                    leadingIcon = if (value == selected) ({ Icon(Icons.Filled.Check, null) }) else null,
                    modifier = Modifier.semantics { if (value == selected) stateDescription = "Selected" },
                )
            }
        }
    }
}

/** Previous / page select / Next. */
@Composable
internal fun Pager(page: Int, pages: Int, onPage: (Int) -> Unit, select: Boolean = false) {
    if (pages <= 1) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        com.elgansayer.renshuuislands.ui.SecondaryButton("Previous", { onPage(page - 1) }, enabled = page > 0)
        if (select) Picker("Page", (0 until pages).map { it to "${it + 1}" }, page, onPage, Modifier.weight(1f))
        else Text("${page + 1} / $pages", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Ri.c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        com.elgansayer.renshuuislands.ui.SecondaryButton("Next", { onPage(page + 1) }, enabled = page + 1 < pages)
    }
}

internal enum class Mark { NONE, CORRECT, WRONG }

/** An answer choice; after answering it shows which was right and which was chosen. */
@Composable
internal fun OptionButton(text: String, mark: Mark, enabled: Boolean, japanese: Boolean, onClick: () -> Unit) {
    val t = Ri.c
    val (edge, fill, ink) = when (mark) {
        Mark.CORRECT -> Triple(t.accent, t.accentSoft, t.accent)
        Mark.WRONG -> Triple(t.red, t.red.copy(alpha = 0.08f), t.red)
        Mark.NONE -> Triple(t.border, t.panelSoft, if (enabled) t.text else t.muted)
    }
    Surface(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(12.dp), color = fill,
        border = BorderStroke(if (mark == Mark.NONE) 1.dp else 2.dp, edge),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics {
            role = Role.Button
            when (mark) {
                Mark.CORRECT -> stateDescription = "Correct answer"
                Mark.WRONG -> stateDescription = "Your answer, incorrect"
                Mark.NONE -> Unit
            }
        },
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            val style = if (japanese) MaterialTheme.typography.titleMedium.copy(localeList = JA) else MaterialTheme.typography.bodyLarge
            Text(text, Modifier.weight(1f), style = style, color = ink)
            when (mark) {
                Mark.CORRECT -> Icon(Icons.Filled.Check, null, tint = ink)
                Mark.WRONG -> Icon(Icons.Filled.Close, null, tint = ink)
                Mark.NONE -> Unit
            }
        }
    }
}

/** Kana-first writing: kanji runs with furigana above, kana elsewhere. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RubyText(pieces: List<Piece>, style: TextStyle, modifier: Modifier = Modifier) {
    val written = pieces.joinToString("") { it.text }
    if (pieces.none { it.ruby != null }) {
        Jp(written, modifier, style)
        return
    }
    val rubyStyle = MaterialTheme.typography.labelMedium.copy(localeList = JA, fontWeight = FontWeight.Normal)
    FlowRow(modifier.clearAndSetSemantics { contentDescription = written }) {
        for (p in pieces) {
            if (p.ruby == null) {
                for (ch in JapaneseText.codePoints(p.text)) Jp(ch, Modifier.align(Alignment.Bottom), style)
            } else {
                Column(Modifier.align(Alignment.Bottom), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(p.ruby!!, style = rubyStyle, color = Ri.c.muted)
                    Jp(p.text, style = style)
                }
            }
        }
    }
}

/** A heading with a show/hide toggle (the web `<details>`). */
@Composable
internal fun Expandable(title: String, initiallyOpen: Boolean, content: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(initiallyOpen) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(open, role = Role.Button, onValueChange = { open = it })
                .semantics { stateDescription = if (open) "Expanded" else "Collapsed" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = Ri.c.text)
            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = Ri.c.muted)
        }
        if (open) {
            Spacer(Modifier.size(8.dp))
            content()
        }
    }
}

/** A labelled switch row whose whole width toggles it. */
@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Ri.c.text)
        Spacer(Modifier.width(12.dp))
        Switch(checked, onCheckedChange = null)
    }
}
