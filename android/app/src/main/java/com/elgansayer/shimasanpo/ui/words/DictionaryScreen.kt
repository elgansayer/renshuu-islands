package com.elgansayer.shimasanpo.ui.words

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.core.words.KanjiBank
import com.elgansayer.shimasanpo.core.words.Review
import com.elgansayer.shimasanpo.core.words.Skill
import com.elgansayer.shimasanpo.core.words.VocabWord
import com.elgansayer.shimasanpo.core.words.Vocabulary
import com.elgansayer.shimasanpo.core.words.WordBank
import com.elgansayer.shimasanpo.core.words.WordDrill
import com.elgansayer.shimasanpo.core.words.WordFilter
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.EmptyState
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.MenuItem
import com.elgansayer.shimasanpo.ui.OverflowMenu
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.Tag
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import kotlin.random.Random

/** The Vocabulary screen (dictionary.js): the word list, its filters and the word drills. */
@Composable
fun DictionaryScreen(
    model: AppModel, onBack: () -> Unit, onOpenIsland: (String) -> Unit,
    /** dictionary.js:99 `course-map` / `course-words`: open the course journey on "map" or "words". */
    onOpenCourse: ((view: String) -> Unit)? = null,
) {
    val data = rememberWordsData(model)
    if (data == null) {
        Column(Modifier.fillMaxSize()) { WordsTopBar("Vocabulary", "Back", onBack); Loading() }
        return
    }
    DictionaryContent(model, data, onBack, onOpenIsland, onOpenCourse)
}

/** Characters to open in the kanji journey from a word ("Learn kanji"); empty opens the hub. */
internal data class KanjiEntry(val chars: List<String>, val title: String, val missedLevel: String? = null)

private data class DictUi(
    val query: String = "",
    /** Chosen level ("all" or N5–N2); null follows the course level (`ui.wordLevel || course.level`). */
    val level: String? = null,
    val filter: WordFilter = WordFilter.ACTIVE,
    val page: Int = 0,
    /** Word whose examples are open. */
    val example: String? = null,
    val drill: WordDrill? = null,
    val kanji: KanjiEntry? = null,
)

@Suppress("UNCHECKED_CAST")
private fun dictSaver(vocab: Vocabulary) = listSaver<DictUi, Any?>(
    save = { u ->
        val d = u.drill
        listOf(
            u.query, u.level, u.filter.key, u.page, u.example,
            d?.skill?.key, d?.words?.map { it.id }?.let(::ArrayList), d?.at, d?.misses?.map { it.id }?.let(::ArrayList), d?.unit,
            d?.options?.let(::ArrayList), d?.answer, d?.choice, d?.heard, d?.review?.let { arrayListOf(it.due, it.step.toString(), it.last) },
            u.kanji?.chars?.let(::ArrayList), u.kanji?.title,
        )
    },
    restore = { l ->
        fun words(i: Int) = (l[i] as List<String>?)?.mapNotNull { vocab.byId[it] } ?: emptyList()
        val drill = (l[5] as String?)?.let { key ->
            val r = l[14] as List<String>?
            WordDrill(
                Skill.entries.first { it.key == key }, words(6), l[7] as Int, words(8), l[9] as String?,
                l[10] as List<String>, l[11] as String, l[12] as Int?, l[13] as Boolean,
                r?.let { Review(it[0], it[1].toInt(), it[2]) },
            )
        }
        DictUi(
            l[0] as String, l[1] as String?, WordFilter.entries.first { it.key == l[2] }, l[3] as Int, l[4] as String?, drill,
            (l[15] as List<String>?)?.let { KanjiEntry(it, l[16] as String) },
        )
    },
)

@Composable
private fun DictionaryContent(model: AppModel, data: WordsData, onBack: () -> Unit, onOpenIsland: (String) -> Unit, onOpenCourse: ((String) -> Unit)?) {
    val learner by model.learner.collectAsState()
    val vocab = data.vocab
    var ui by rememberSaveable(stateSaver = dictSaver(vocab)) { mutableStateOf(DictUi()) }
    val bank = remember(learner.dictionary) { WordBank.from(learner.dictionary) }
    val today = model.today()

    val open = ui.kanji
    if (open != null) {
        KanjiJourneyView(model, data, open, backLabel = "Back to vocabulary", embedded = true, onBack = { ui = ui.copy(kanji = null) }, onOpenIsland = onOpenIsland)
        return
    }
    val learnKanji: (String) -> Unit = { jp ->
        model.preview.stop()
        ui = ui.copy(kanji = KanjiEntry(data.kanji.chars(jp), "Kanji in this word"))
    }
    val drill = ui.drill
    if (drill != null) {
        BackHandler { model.preview.stop(); ui = ui.copy(drill = null, example = null) }
        DrillView(model, data, drill, bank, learner.settingBool("spacing"), ui.example,
            setDrill = { ui = ui.copy(drill = it) },
            setExample = { ui = ui.copy(example = it) },
            close = { model.preview.stop(); ui = ui.copy(drill = null, example = null) },
            learnKanji = learnKanji, onOpenIsland = onOpenIsland,
        )
        return
    }

    val level = ui.level ?: learner.courseLevel
    val matches = remember(ui.query, level, ui.filter, bank, today) { vocab.matches(bank, ui.query, level, ui.filter, today) }
    val pages = (matches.size + Vocabulary.PER_PAGE - 1) / Vocabulary.PER_PAGE
    val page = ui.page.coerceIn(0, maxOf(0, pages - 1))
    val shown = matches.drop(page * Vocabulary.PER_PAGE).take(Vocabulary.PER_PAGE)
    val skills = remember(matches, bank) { vocab.skillsFor(matches, bank) }
    val list = rememberLazyListState()
    ScrollTopOn(list, "page:$page")
    val levels = listOf("all" to "All levels") + data.content.levels.map { it to it }

    val links = buildList {
        if (onOpenCourse != null) {
            add(MenuItem("Island map") { model.preview.stop(); onOpenCourse("map") })
            add(MenuItem("Search sentences") { model.preview.stop(); onOpenCourse("words") })
        }
        add(MenuItem("Learn kanji") { model.preview.stop(); ui = ui.copy(kanji = KanjiEntry(emptyList(), "")) })
    }

    Column(Modifier.fillMaxSize()) {
        WordsTopBar("Vocabulary", "Back", onBack, actions = { OverflowMenu(links) })
        LazyColumn(Modifier.weight(1f), list, contentPadding = PaddingValues(top = Space.sm, bottom = Space.xl), horizontalAlignment = Alignment.CenterHorizontally) {
            item {
                Column(Narrow.padding(horizontal = Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    RiCard {
                        OutlinedTextField(
                            ui.query, { ui = ui.copy(query = it, page = 0) }, Modifier.fillMaxWidth(),
                            label = { Text("Find a word") }, placeholder = { Text("English, kana or kanji") },
                            leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        )
                        Spacer(Modifier.height(Space.md))
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.md)) {
                            Picker("Level", levels, level, { ui = ui.copy(level = it, page = 0) }, Modifier.weight(1f))
                            Picker("Show", WordFilter.entries.map { it to it.label }, ui.filter, { ui = ui.copy(filter = it, page = 0) }, Modifier.weight(1f))
                        }
                    }
                    Column(Modifier.padding(top = Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
                        Text(
                            "${count(matches.size)} entries", Modifier.semantics { heading() },
                            style = MaterialTheme.typography.titleLarge, color = Ri.c.textPrimary,
                        )
                        Body("Study up to ten words at a time. Reviews come first.", muted = true)
                        if (skills.isNotEmpty()) DrillButtons(skills) { s ->
                            model.preview.stop()
                            val d = vocab.startDrill(s, matches, bank, ui.filter, model.today(), Random)
                            if (d == null) model.toast(Vocabulary.NONE_DUE) else { ui = ui.copy(drill = d, example = null) }
                        }
                        Expandable("How drills are scheduled", initiallyOpen = false) {
                            Body("Reading, meaning and listening each have their own schedule. Listening leaves out ambiguous readings.")
                        }
                    }
                }
            }
            items(shown, key = { it.id }) { w ->
                WordRow(model, data, w, bank, today, ui.example == w.id, learner.settingBool("spacing"),
                    onPark = { model.preview.stop(); model.update { s -> s.copy(dictionary = WordBank.togglePark(s.dictionary, w.id)) } },
                    onExamples = { model.preview.stop(); ui = ui.copy(example = if (ui.example == w.id) null else w.id) },
                    learnKanji = learnKanji, onOpenIsland = onOpenIsland,
                )
            }
            if (matches.isEmpty()) item {
                EmptyState(Icons.Filled.Search, "No matching words", Narrow.padding(horizontal = Space.gutter), body = "Try a different level or filter.")
            }
            item {
                Column(Narrow.padding(horizontal = Space.gutter)) {
                    if (shown.isNotEmpty()) HorizontalDivider(color = Ri.c.borderSubtle)
                    Spacer(Modifier.height(Space.lg))
                    Pager(page, pages, { model.preview.stop(); ui = ui.copy(page = it) }, select = true)
                }
            }
        }
    }
}

/**
 * The ways to start a drill, as one row of equal buttons (Meaning filled, the others tonal). Labels
 * may wrap onto two lines; at a large font scale the buttons stack so none is squeezed.
 */
@Composable
private fun DrillButtons(skills: List<Skill>, onStart: (Skill) -> Unit) {
    val stacked = LocalDensity.current.fontScale > 1.3f
    val button: @Composable (Skill, Modifier) -> Unit = { s, m -> DrillButton(s.title, s == Skill.MEANING, m) { onStart(s) } }
    if (stacked) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        for (s in skills) button(s, Modifier.fillMaxWidth())
    } else Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        for (s in skills) button(s, Modifier.weight(1f).fillMaxHeight())
    }
}

/** A filled drill button with a tighter side padding than [PrimaryButton], so three fit a phone's width. */
@Composable
private fun DrillButton(text: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = Ri.c
    Button(
        onClick, modifier.heightIn(min = 48.dp), shape = Radius.md,
        colors = if (primary) ButtonDefaults.buttonColors(containerColor = t.primary, contentColor = t.onPrimary)
        else ButtonDefaults.buttonColors(containerColor = t.primaryContainer, contentColor = t.onPrimaryContainer),
        contentPadding = PaddingValues(horizontal = Space.sm, vertical = Space.sm),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
private fun WordRow(
    model: AppModel, data: WordsData, w: VocabWord, bank: WordBank, today: String, expanded: Boolean, spacing: Boolean,
    onPark: () -> Unit, onExamples: () -> Unit, learnKanji: (String) -> Unit, onOpenIsland: (String) -> Unit,
) {
    val r = bank[w.id]
    val evidence = Skill.entries.filter { r?.reviews?.containsKey(it) == true }.joinToString(" / ") { s ->
        s.title + " · " + when { bank.due(w.id, s, today) -> "due"; bank.checked(w.id, s) -> "checked"; else -> "learning" }
    }
    Column(Narrow.padding(horizontal = Space.gutter)) {
        HorizontalDivider(color = Ri.c.borderSubtle)
        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = Space.md), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                WordTitle(w.jp, w.k, Modifier.weight(1f))
                Tag(w.level)
            }
            Text(w.meaning, style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
            if (evidence.isNotEmpty()) Text(evidence, style = MaterialTheme.typography.labelMedium, color = Ri.c.textSecondary)
            Spacer(Modifier.height(Space.xs))
            Actions {
                AudioButton("Japanese", { model.say("word:${w.id}:ja", w.k, Lang.JA) })
                AudioButton("English", { model.say("word:${w.id}:en", w.meaning, Lang.EN) })
                SecondaryButton("Examples", onExamples, selected = expanded)
                if (data.kanji.chars(w.jp).isNotEmpty()) QuietButton("Learn kanji", { learnKanji(w.jp) })
                QuietButton(if (r?.parked == true) "Bring back" else "I know this", onPark)
            }
            if (expanded) Examples(model, data, w, spacing, onOpenIsland)
        }
    }
}

/** `examples(w)`: up to three course lines that use the word (or its stem). */
@Composable
private fun Examples(model: AppModel, data: WordsData, w: VocabWord, spacing: Boolean, onOpenIsland: (String) -> Unit) {
    val ex = remember(w.id) { data.vocab.examples(w) }
    // A nested area, so the examples read as part of this word rather than as the next row.
    Column(Modifier.fillMaxWidth().padding(top = Space.md).clip(Radius.md).background(Ri.c.surface2).padding(Space.md)) {
        if (ex.lines.isEmpty()) {
            Body("This spelling has no example in the current course. Try the Words & kanji search for related forms.", muted = true)
            return@Column
        }
        Text(if (ex.exact) "Matching lines" else "Related spellings", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
        ex.lines.forEachIndexed { i, s ->
            if (i > 0) HorizontalDivider(Modifier.padding(top = Space.md), color = Ri.c.borderSubtle)
            Spacer(Modifier.height(Space.md))
            Jp(s.ttsText, style = Ri.jp.body)
            Jp(shownKana(s, spacing), style = Ri.jp.inline, color = Ri.c.textSecondary)
            Body(s.english)
            Spacer(Modifier.height(Space.sm))
            Actions {
                AudioButton("Japanese", { model.sayLine(s.id, Lang.JA) })
                AudioButton("English", { model.sayLine(s.id, Lang.EN) })
                data.content.island(s.islandId)?.let { u -> SecondaryButton(u.name, { model.preview.stop(); onOpenIsland(u.id) }) }
            }
        }
    }
}

@Composable
private fun DrillView(
    model: AppModel, data: WordsData, d: WordDrill, bank: WordBank, spacing: Boolean, example: String?,
    setDrill: (WordDrill) -> Unit, setExample: (String?) -> Unit, close: () -> Unit,
    learnKanji: (String) -> Unit, onOpenIsland: (String) -> Unit,
) {
    val vocab = data.vocab
    val learner by model.learner.collectAsState()
    val current by androidx.compose.runtime.rememberUpdatedState(d)
    // Listening: the word counts as heard only after it has played to the end without an error
    // (the preview player's completion callback), never when the play was stopped or failed.
    var tries by remember { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    ScrollTopOn(list, "${d.skill}:${d.at}:${d.words.joinToString(",") { it.id }}")
    Column(Modifier.fillMaxSize()) {
        WordsTopBar("Vocabulary", "Back to word list", close, context = "${d.skill.title} · ${minOf(d.at + 1, d.words.size)} / ${d.words.size}")
        LazyColumn(Modifier.weight(1f), list, contentPadding = PaddingValues(top = Space.sm, bottom = Space.xl), horizontalAlignment = Alignment.CenterHorizontally) {
            item {
                Column(Narrow.padding(horizontal = Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    val unit = d.unit
                    if (unit != null) SecondaryButton("Return to island", { model.preview.stop(); onOpenIsland(unit) })
                    if (d.finished) {
                        RiCard {
                            Heading("${d.words.size - d.misses.size} / ${d.words.size} correct", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.height(Space.sm))
                            Body("Missed words stay due. Get a word right on a different day to extend its review interval.")
                            Spacer(Modifier.height(Space.md))
                            Actions {
                                if (d.misses.isNotEmpty()) PrimaryButton("Retry missed", {
                                    vocab.retry(d, bank, model.today(), Random)?.let(setDrill); setExample(null)
                                })
                                SecondaryButton("Study more", close)
                            }
                        }
                    } else {
                        Question(model, data, d, learner.kanji, learner.course, example, spacing, bank,
                            hear = { w ->
                                tries++
                                model.say("hear:${w.id}#$tries", w.k, Lang.JA) { done ->
                                    val c = current
                                    if (done && c.word?.id == w.id) setDrill(c.copy(heard = true))
                                }
                            },
                            setDrill = setDrill, setExample = setExample, learnKanji = learnKanji, onOpenIsland = onOpenIsland)
                    }
                }
            }
        }
    }
}

@Composable
private fun Question(
    model: AppModel, data: WordsData, d: WordDrill, kanjiJson: kotlinx.serialization.json.JsonObject, course: kotlinx.serialization.json.JsonObject,
    example: String?, spacing: Boolean, bank: WordBank, hear: (VocabWord) -> Unit,
    setDrill: (WordDrill) -> Unit, setExample: (String?) -> Unit, learnKanji: (String) -> Unit, onOpenIsland: (String) -> Unit,
) {
    val vocab = data.vocab
    val w = d.word ?: return
    val audio = d.skill == Skill.LISTENING
    val reading = d.skill == Skill.READING
    RiCard {
        Heading(
            when { reading -> "How do you read this?"; audio -> "Which meaning did you hear?"; else -> "What does it mean?" },
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(Space.md))
        if (!(audio || (!d.answered && reading))) {
            SecondaryButton("Listen", { model.say("word:${w.id}:ja", w.k, Lang.JA) })
            Spacer(Modifier.height(Space.md))
        }
        if (audio) {
            AudioButton(if (d.heard) "Replay" else "Listen", { hear(w) }, primary = true)
        } else if (reading) {
            Jp(w.jp, style = MaterialTheme.typography.displaySmall)
        } else if (vocab.ambiguous(w)) {
            Jp(w.jp + "　" + w.k, style = MaterialTheme.typography.displaySmall)
        } else {
            val preview = (course["kanji"] as? kotlinx.serialization.json.JsonPrimitive)?.content == "true"
            val pieces = remember(w.id, kanjiJson, preview, spacing) { data.writing.render(w.jp, w.k, KanjiBank.from(kanjiJson), preview, spacing) }
            RubyText(pieces, MaterialTheme.typography.displaySmall)
        }
        Spacer(Modifier.height(Space.lg))
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            d.options.forEachIndexed { i, x ->
                val mark = when { !d.answered -> Mark.NONE; x == d.answer -> Mark.CORRECT; i == d.choice -> Mark.WRONG; else -> Mark.NONE }
                OptionButton(x, mark, enabled = d.canAnswer, japanese = reading) {
                    model.preview.stop()
                    val next = vocab.answer(d, i, bank, model.today()) ?: return@OptionButton
                    val right = next.correct
                    val today = model.today()
                    setDrill(next)
                    model.update { s -> s.copy(dictionary = WordBank.answer(s.dictionary, w.id, d.skill, right, today)) }
                }
            }
        }
        if (d.answered) {
            Spacer(Modifier.height(Space.lg))
            HorizontalDivider(color = Ri.c.borderSubtle)
            Spacer(Modifier.height(Space.md))
            Text(
                if (d.correct) "Correct" else "Review this word",
                Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleLarge, color = if (d.correct) Ri.c.primary else Ri.c.danger,
            )
            Jp(w.jp + "　" + w.k, style = Ri.jp.body)
            Body(w.meaning + (d.review?.let { " · Next review ${it.due}" } ?: ""))
            Spacer(Modifier.height(Space.md))
            Actions {
                PrimaryButton(if (d.at == d.words.size - 1) "Finish" else "Next word", {
                    model.preview.stop(); setExample(null); setDrill(vocab.next(d, Random))
                })
                if (data.kanji.chars(w.jp).isNotEmpty()) SecondaryButton("Learn kanji", { learnKanji(w.jp) })
                AudioButton("Hear English", { model.say("word:${w.id}:en", w.meaning, Lang.EN) })
                SecondaryButton("Examples", { setExample(if (example == w.id) null else w.id) }, selected = example == w.id)
            }
            if (example == w.id) Examples(model, data, w, spacing, onOpenIsland)
            // Native addition: a word that keeps slipping gets a memory-hook suggestion.
            if (!d.correct && bank.sticky(w.id)) StickyWord(model, w, bank.misses(w.id))
        }
    }
}

@Composable
private fun StickyWord(model: AppModel, w: VocabWord, misses: Int) {
    val session: com.elgansayer.shimasanpo.ui.ai.AiSession = androidx.lifecycle.viewmodel.compose.viewModel()
    Spacer(Modifier.height(Space.lg))
    HorizontalDivider(color = Ri.c.borderSubtle)
    Spacer(Modifier.height(Space.md))
    Text("This word keeps slipping", style = MaterialTheme.typography.titleMedium, color = Ri.c.textPrimary)
    Body("Missed $misses times. Picture something vivid that sounds like ${w.k} and links it to \"${w.meaning}\".", muted = true)
    Spacer(Modifier.height(Space.sm))
    com.elgansayer.shimasanpo.ui.ai.MemoryHookEditor(model, session, w.k, w.meaning)
}
