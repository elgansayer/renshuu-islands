package com.elgansayer.shimasanpo.ui.words

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.walk.Lang
import com.elgansayer.shimasanpo.core.words.KanjiBank
import com.elgansayer.shimasanpo.core.words.KanjiJourney
import com.elgansayer.shimasanpo.core.words.KanjiMove
import com.elgansayer.shimasanpo.core.words.KanjiPage
import com.elgansayer.shimasanpo.core.words.KanjiQuestion
import com.elgansayer.shimasanpo.core.words.KanjiSource
import com.elgansayer.shimasanpo.core.words.KanjiStep
import com.elgansayer.shimasanpo.core.words.VocabWord
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.random.Random
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.JA

/** The kanji journey (kanji.js): character list, study, reading and spelling checks, and sets. */
@Composable
fun KanjiScreen(
    model: AppModel, onBack: () -> Unit,
    /** A focused selection (web `kanji-text`), e.g. characters from missed exam questions. */
    chars: List<String> = emptyList(), title: String = "",
    /** Opens the "Exam mistakes" list for this level (web `kanji-missed`). */
    missedLevel: String? = null,
) {
    val data = rememberWordsData(model)
    if (data == null) {
        Column(Modifier.fillMaxSize()) { WordsTopBar("Learn kanji", "Back", onBack); Loading() }
        return
    }
    val entry = when {
        missedLevel != null -> KanjiEntry(emptyList(), "", missedLevel)
        chars.isNotEmpty() -> KanjiEntry(chars, title)
        else -> null
    }
    KanjiJourneyView(model, data, entry = entry, backLabel = "Back", embedded = false, onBack = onBack, onOpenIsland = null)
}

@Suppress("UNCHECKED_CAST")
private val pageSaver = listSaver<KanjiPage, Any?>(
    save = { p ->
        listOf(
            p.source.key, p.level, p.query, p.page, ArrayList(p.set), p.title, p.current, p.word, p.linePage, p.wordPage,
            p.q?.step?.name, p.q?.options?.let(::ArrayList), p.q?.answer, p.q?.choice, p.complete?.let(::ArrayList),
        )
    },
    restore = { l ->
        KanjiPage(
            source = KanjiSource.entries.first { it.key == l[0] }, level = l[1] as String, query = l[2] as String, page = l[3] as Int,
            set = l[4] as List<String>, title = l[5] as String, current = l[6] as String?, word = l[7] as Int,
            linePage = l[8] as Int, wordPage = l[9] as Int,
            q = (l[10] as String?)?.let { KanjiQuestion(KanjiStep.valueOf(it), l[11] as List<String>, l[12] as String, l[13] as Int?) },
            complete = l[14] as List<String>?,
        )
    },
)

/**
 * The journey shared by [KanjiScreen] and the vocabulary's "Learn kanji" links. [entry] opens a
 * focused selection; [embedded] makes system back leave the journey from the list too.
 */
@Composable
internal fun KanjiJourneyView(
    model: AppModel, data: WordsData, entry: KanjiEntry?, backLabel: String, embedded: Boolean,
    onBack: () -> Unit, onOpenIsland: ((String) -> Unit)?,
) {
    val learner by model.learner.collectAsState()
    val journey = data.journey
    val stored = remember(learner.kanji) { KanjiBank.from(learner.kanji) }
    // Changes show at once; the saved state replaces this copy as soon as it arrives.
    var local by remember { mutableStateOf<KanjiBank?>(null) }
    LaunchedEffect(stored) { local = null }
    val bank = local ?: stored
    var page by rememberSaveable(stateSaver = pageSaver) {
        mutableStateOf(
            when {
                entry?.missedLevel != null -> journey.fromMistakes(entry.missedLevel)
                entry != null && entry.chars.isNotEmpty() -> journey.listFrom(bank, entry.chars, entry.title).page
                else -> KanjiPage()
            },
        )
    }
    val today = model.today()
    val exams = learner.exams

    fun commit(m: KanjiMove, resetPreview: Boolean = false) {
        val before = bank
        page = m.page
        if (m.bank != before || resetPreview) {
            local = m.bank
            model.update { s ->
                val kanji = KanjiBank.from(s.kanji).rebase(before, m.bank).toJson()
                if (resetPreview) s.copy(kanji = kanji, course = JsonObject(s.course + ("kanji" to JsonPrimitive(false)))) else s.copy(kanji = kanji)
            }
        }
        m.toast?.let(model::toast)
    }
    fun act(f: () -> KanjiMove) { model.preview.stop(); commit(f()) }
    fun go(p: KanjiPage) { model.preview.stop(); page = p }

    // A selection that opens one character records it as the last one viewed.
    LaunchedEffect(Unit) { page.current?.let { k -> if (bank.last != k) commit(KanjiMove(page, bank.copy(last = k))) } }

    val inner = page.current != null || page.complete != null
    val goUp = { if (inner) go(journey.list(page)) else { model.preview.stop(); onBack() } }
    BackHandler(enabled = embedded || inner) { goUp() }

    val list = rememberLazyListState()
    ScrollTopOn(list, "${page.current}:${page.complete}:${page.q?.step}:${page.source}")

    val prefs: @Composable () -> Unit = {
        Preferences(bank, onMode = { m -> commit(KanjiMove(page, bank.copy(mode = m)), resetPreview = true) },
            onRuby = { commit(KanjiMove(page, bank.copy(ruby = !bank.ruby)), resetPreview = true) })
    }
    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val current = page.current
        val complete = page.complete
        when {
            current != null -> study(model, data, page, bank, today, learner.retired, learner.settingBool("spacing"), goUp, ::act, ::go, onOpenIsland)
            complete != null -> item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WordsTopBar("Learn kanji", "Kanji list", goUp)
                Column(Narrow.padding(horizontal = 16.dp)) {
                    RiCard {
                        val missed = complete.filter { !bank.known(it) }
                        Heading("${complete.size - missed.size} / ${complete.size} unlocked", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(8.dp))
                        Body(if (missed.isNotEmpty()) "Characters you missed are ready to practise again." else "You’ll see these kanji in study when you know the whole group.")
                        Spacer(Modifier.height(12.dp))
                        Actions { for (k in complete) SecondaryButton("$k · ${bank.status(k, today)}", { act { journey.choose(page, bank, k) } }) }
                        Spacer(Modifier.height(16.dp))
                        prefs()
                        Spacer(Modifier.height(12.dp))
                        Actions {
                            SecondaryButton("Kanji list", { go(journey.list(page)) })
                            if (missed.isNotEmpty()) PrimaryButton("Retry missed", { act { journey.again(page, bank) } })
                            else PrimaryButton("Study more", { act { journey.batch(page, bank, model.today(), exams) } })
                        }
                    }
                }
                }
            }
            else -> hub(model, data, page, bank, today, exams, backLabel, goUp, ::act, ::go, prefs)
        }
    }
}

@Composable
private fun Preferences(bank: KanjiBank, onMode: (String) -> Unit, onRuby: () -> Unit) {
    Text("Japanese writing in study", style = MaterialTheme.typography.labelMedium, color = Ri.c.textSecondary)
    Spacer(Modifier.height(6.dp))
    Choices(listOf(KanjiBank.KANA to "Kana only", KanjiBank.LEARNED to "Learned kanji", KanjiBank.ALL to "All kanji"), bank.mode, onMode)
    Spacer(Modifier.height(6.dp))
    SwitchRow("Show kana above kanji (furigana)", bank.ruby) { onRuby() }
}

private fun LazyListScope.hub(
    model: AppModel, data: WordsData, page: KanjiPage, bank: KanjiBank, today: String, exams: JsonObject, backLabel: String,
    goUp: () -> Unit, act: (() -> KanjiMove) -> Unit, go: (KanjiPage) -> Unit, prefs: @Composable () -> Unit,
) {
    val journey = data.journey
    val index = data.kanji
    val summary = bank.summary(today)
    val title = if (page.focus) page.title.ifEmpty { page.source.label } else "Learn kanji"
    item {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WordsTopBar(title, backLabel, goUp)
            Small("${summary.unlocked} unlocked · ${summary.due} due", Narrow.padding(horizontal = 16.dp))
        }
    }
    if (!page.focus && page.source == KanjiSource.PATH && page.level == "all" && page.query.isEmpty()) item {
        val next = remember(bank, today, exams) { journey.next(bank, today, exams) }
        val missed = remember(exams) { index.missed(exams, "all") }
        val glyph = next.key ?: bank.last ?: index.start[0]
        val qs = bank.session
        Column(Narrow.padding(16.dp)) {
            RiCard(highlighted = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Jp(glyph, style = MaterialTheme.typography.displaySmall.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize * 1.6f))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Kicker(next.kicker)
                        Heading(index.cue(glyph), style = MaterialTheme.typography.titleLarge)
                        Small("${index.start.count(bank::known)} / ${index.start.size} starter characters unlocked")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Actions {
                    if (qs != null) PrimaryButton("Continue set · ${qs.at + 1} / ${qs.keys.size}", { act { journey.continueSet(page, bank) } })
                    else if (next.key != null) PrimaryButton("Learn up to 5", { act { journey.start(page, bank, model.today(), exams) } })
                    if (summary.due > 0) SecondaryButton("Review ${summary.due}", { go(journey.filter(page, KanjiSource.DUE)) })
                    if (missed.isNotEmpty()) SecondaryButton("From mistakes · ${missed.size}", { go(journey.filter(page, KanjiSource.MISSED)) })
                    val last = bank.last
                    if (last != null) SecondaryButton("Last character", { act { journey.choose(page, bank, last) } })
                }
            }
        }
    }
    item {
        Column(Narrow.padding(horizontal = 16.dp, vertical = 8.dp)) {
            RiCard(padding = 16.dp) {
                Expandable("How kanji appear as you learn", initiallyOpen = !page.focus && bank.records.isEmpty()) {
                    Body("Practise reading a real word and picking its spelling. Pass both checks or mark the character known to use it in study. A compound stays in kana until you know all its kanji. Kana above the word shows its reading in that sentence.")
                    Spacer(Modifier.height(8.dp))
                    Body("Review on a later day to strengthen recall. Missing a check brings the character back for study. Reading tests keep the original script.")
                    Spacer(Modifier.height(12.dp))
                    prefs()
                }
            }
        }
    }
    if (page.source == KanjiSource.MISSED) item {
        Body("Tested characters come first. Others are here for context. Skip any you know.", Narrow.padding(horizontal = 16.dp, vertical = 4.dp))
    }
    item {
        val pool = remember(page.source, page.level, page.query, page.set, bank, today, exams) { journey.pool(page, bank, today, exams) }
        val n = pool.size
        val p = journey.clampPage(page.page, n)
        val pages = (n + KanjiJourney.PER_PAGE - 1) / KanjiJourney.PER_PAGE
        Column(Narrow.padding(horizontal = 16.dp, vertical = 8.dp)) {
            RiCard(padding = 16.dp) {
                Heading(if (page.focus) "Characters to study" else "Find a character", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    page.query, { go(page.copy(query = it.take(120), page = 0)) }, Modifier.fillMaxWidth(),
                    label = { Text("Search") }, placeholder = { Text("Kanji, kana or English") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Picker(
                        "Collection", KanjiSource.entries.filter { it != KanjiSource.SET || page.set.isNotEmpty() }.map { it to it.label }, page.source,
                        { go(page.copy(source = it, title = "", page = 0)) }, Modifier.weight(1f),
                    )
                    Picker(
                        "Level", listOf("all" to "All levels") + index.levels.map { it to it }, page.level,
                        { go(page.copy(level = it, page = 0)) }, Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${count(n)} characters · ${pool.count(bank::known)} unlocked", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
                    if (n > 0) PrimaryButton("Study up to 5", { act { journey.batch(page, bank, model.today(), exams) } })
                }
                Spacer(Modifier.height(12.dp))
                if (n == 0) Body(journey.emptyText(page), muted = true)
                Grid(pool.drop(p * KanjiJourney.PER_PAGE).take(KanjiJourney.PER_PAGE)) { k ->
                    Tile(k, index.cue(k), "${index.info(k)?.level} · ${bank.status(k, today)}") { act { journey.choose(page, bank, k) } }
                }
                Spacer(Modifier.height(8.dp))
                Pager(p, pages, { go(page.copy(page = it)) })
            }
            Spacer(Modifier.height(8.dp))
            Small("The levels organise examples in this app. They are study suggestions, not official JLPT lists. Includes the repeat mark 々.")
        }
    }
}

/** Tiles in as many columns as fit (two on a phone, more on a tablet or in landscape). */
@Composable
private fun Grid(keys: List<String>, tile: @Composable (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = (maxWidth / 168.dp).toInt().coerceIn(1, 4)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in keys.chunked(cols)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in row) Column(Modifier.weight(1f)) { tile(k) }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Tile(k: String, cue: String, meta: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick, shape = Radius.md, color = Ri.c.surface2, border = BorderStroke(1.dp, Ri.c.borderStrong),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { role = Role.Button },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Jp(k, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(cue, style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
                Small(meta)
            }
        }
    }
}

/** Japanese and English audio for one of a character's words (`wordMedia`). */
@Composable
private fun WordMedia(model: AppModel, w: VocabWord) {
    AudioButton("Japanese", { model.say("kanji-word:${w.jp}:ja", w.k, Lang.JA) })
    AudioButton("English", { model.say("kanji-word:${w.jp}:en", w.meaning, Lang.EN) })
}

private fun LazyListScope.study(
    model: AppModel, data: WordsData, page: KanjiPage, bank: KanjiBank, today: String, retired: Set<String>, spacing: Boolean,
    goUp: () -> Unit, act: (() -> KanjiMove) -> Unit, go: (KanjiPage) -> Unit, onOpenIsland: ((String) -> Unit)?,
) {
    val journey = data.journey
    val index = data.kanji
    val k = page.current ?: return
    val info = index.info(k) ?: return
    val w = info.words.getOrNull(page.word) ?: info.words.firstOrNull() ?: return
    val part = journey.sessionPart(page, bank)
    item {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WordsTopBar(part?.let { "Character ${it.at + 1} of ${it.keys.size}" } ?: "Character study", "Kanji list", goUp)
            Small("${info.level} · ${bank.status(k, today)}", Narrow.padding(horizontal = 16.dp))
        }
    }
    val q = page.q
    if (q != null) {
        item { Column(Narrow.padding(16.dp)) { Quiz(model, data, page, bank, k, w, q, act, go) } }
        return
    }
    item {
        val known = bank.known(k)
        val others = index.chars(w.jp).filter { it != k }
        Column(Narrow.padding(16.dp)) {
            RiCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Jp(k, style = MaterialTheme.typography.displaySmall.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize * 1.8f))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Heading(index.cue(k), style = MaterialTheme.typography.headlineSmall)
                        AudioButton("Hear meaning", { model.say("cue:$k", index.cue(k), Lang.EN) })
                        bank.records[k]?.due?.let { Small("Next review · $it") }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Jp(w.jp, style = MaterialTheme.typography.titleLarge, weight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Jp(w.k, style = MaterialTheme.typography.titleMedium, color = Ri.c.textSecondary)
                }
                Body(w.meaning)
                Spacer(Modifier.height(8.dp))
                Actions { WordMedia(model, w) }
                if (others.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Body("Also in this word")
                    Spacer(Modifier.height(6.dp))
                    Actions { for (ch in others) SecondaryButton("$ch · ${index.cue(ch)}", { act { journey.choose(page, bank, ch) } }) }
                }
                Spacer(Modifier.height(16.dp))
                Actions {
                    PrimaryButton("Check reading & spelling", { go(journey.check(page, Random)) })
                    if (known) SecondaryButton("Learn again", { act { journey.reset(page, bank, model.today()) } })
                    else SecondaryButton("I know this kanji", { act { journey.markKnown(page, bank, model.today()) } })
                    if (known && part != null) SecondaryButton("Continue set", { act { journey.advance(page, bank) } })
                }
                Spacer(Modifier.height(8.dp))
                Body(
                    when {
                        !known -> "Both checks unlock this character. Mark it known if you already recognise it."
                        bank.mode == KanjiBank.KANA -> "Unlocked. To see it in study, select Learned kanji."
                        else -> "Unlocked in study. Words with other kanji appear when you know the whole group."
                    },
                    muted = true,
                )
            }
        }
    }
    item {
        val words = info.words
        val pages = (words.size + KanjiJourney.WORDS_PER_PAGE - 1) / KanjiJourney.WORDS_PER_PAGE
        val wp = page.wordPage.coerceIn(0, maxOf(0, pages - 1))
        Column(Narrow.padding(horizontal = 16.dp, vertical = 8.dp)) {
            RiCard {
                Kicker("Where it appears")
                Heading("${words.size} ${plural(words.size, "word", "words")} with $k", style = MaterialTheme.typography.titleMedium)
                Body("Listen to the whole word. The same character can sound different in another word.", muted = true)
                words.drop(wp * KanjiJourney.WORDS_PER_PAGE).take(KanjiJourney.WORDS_PER_PAGE).forEachIndexed { j, x ->
                    val n = wp * KanjiJourney.WORDS_PER_PAGE + j
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = Ri.c.borderSubtle)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Jp(x.jp, style = MaterialTheme.typography.titleMedium, weight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Jp(x.k, style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
                    }
                    Body(x.meaning)
                    Spacer(Modifier.height(6.dp))
                    Actions {
                        WordMedia(model, x)
                        if (n != page.word) SecondaryButton("Study this word", { act { journey.choose(page, bank, k, n) } })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Pager(wp, pages, { go(page.copy(wordPage = it)) })
            }
        }
    }
    item {
        val lines = info.lines
        val islands = lines.map { it.islandId }.toSet().size
        val pages = (lines.size + KanjiJourney.LINES_PER_PAGE - 1) / KanjiJourney.LINES_PER_PAGE
        val lp = page.linePage.coerceIn(0, maxOf(0, pages - 1))
        Column(Narrow.padding(horizontal = 16.dp, vertical = 8.dp)) {
            RiCard {
                Heading("${count(lines.size)} ${plural(lines.size, "line", "lines")} in $islands ${plural(islands, "island", "islands")}", style = MaterialTheme.typography.titleMedium)
                for (s in lines.drop(lp * KanjiJourney.LINES_PER_PAGE).take(KanjiJourney.LINES_PER_PAGE)) {
                    val u = data.content.island(s.islandId)
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = Ri.c.borderSubtle)
                    Spacer(Modifier.height(10.dp))
                    Kicker("${u?.level ?: s.level} · ${u?.name ?: s.islandId} · Line ${s.id.substringAfterLast('-')}")
                    Text(
                        buildAnnotatedString {
                            val parts = s.ttsText.split(k)
                            parts.forEachIndexed { i, t ->
                                append(t)
                                if (i < parts.size - 1) withStyle(SpanStyle(color = Ri.c.primary, background = Ri.c.primaryContainer, fontWeight = FontWeight.Bold)) { append(k) }
                            }
                        },
                        style = MaterialTheme.typography.titleMedium.copy(localeList = JA), color = Ri.c.textPrimary,
                    )
                    Jp(shownKana(s, spacing), style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
                    Body(s.english)
                    Spacer(Modifier.height(6.dp))
                    Actions {
                        AudioButton("Japanese", { model.sayLine(s.id, Lang.JA) })
                        AudioButton("English", { model.sayLine(s.id, Lang.EN) })
                        if (s.islandId in retired) Small("Island set aside", Modifier.padding(vertical = 14.dp))
                        else if (onOpenIsland != null) SecondaryButton("Open island", { model.preview.stop(); onOpenIsland(s.islandId) })
                    }
                }
                if (lines.isEmpty()) Body("This character has no island sentence yet. Use the words above for practice.", muted = true)
                Spacer(Modifier.height(8.dp))
                Pager(lp, pages, { go(page.copy(linePage = it)) })
                if (info.papers.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Expandable("Found in ${info.papers.size} mock ${plural(info.papers.size, "paper", "papers")}", initiallyOpen = false) {
                        Body("These papers use the character in a question, passage or answer choice. It may be part of a name.")
                        for (l in index.levels) {
                            val ns = info.papers.filter { it.startsWith(l) }.map { it.takeLast(1) }
                            if (ns.isNotEmpty()) Body("$l · ${plural(ns.size, "Paper", "Papers")} ${ns.joinToString(", ")}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Quiz(
    model: AppModel, data: WordsData, page: KanjiPage, bank: KanjiBank, k: String, w: VocabWord, q: KanjiQuestion,
    act: (() -> KanjiMove) -> Unit, go: (KanjiPage) -> Unit,
) {
    val journey = data.journey
    val read = q.step == KanjiStep.READ
    val yes = q.correct
    val part = journey.sessionPart(page, bank)
    val end = part != null && part.at + 1 == part.keys.size
    RiCard {
        Kicker(if (read) "1 · Reading" else "2 · Spelling")
        Heading(if (read) "How do you read this word?" else "Which spelling is right?", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Jp(if (read) w.jp else w.k, style = MaterialTheme.typography.displaySmall)
        Body(w.meaning)
        if (!read) {
            Spacer(Modifier.height(8.dp))
            Actions { WordMedia(model, w) }
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            q.options.forEachIndexed { i, v ->
                val mark = when { !q.answered -> Mark.NONE; v == q.answer -> Mark.CORRECT; i == q.choice -> Mark.WRONG; else -> Mark.NONE }
                OptionButton(v, mark, enabled = !q.answered, japanese = true) { act { journey.answer(page, bank, i, model.today()) } }
            }
        }
        if (q.answered) {
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Ri.c.borderSubtle)
            Spacer(Modifier.height(12.dp))
            Text(
                when {
                    !yes -> "Let’s practise that word again"
                    read -> "Correct. Now pick the spelling."
                    (bank.records[k]?.step ?: 0) >= 2 -> "Remembered on another day"
                    else -> "Character unlocked"
                },
                Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleLarge, color = if (yes) Ri.c.primary else Ri.c.danger,
            )
            if (!(yes && read)) {
                Spacer(Modifier.height(6.dp))
                Jp("${w.jp}　${w.k} · ${w.meaning}", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                Actions { WordMedia(model, w) }
            }
            if (yes && !read) bank.records[k]?.due?.let { Body("Next review · $it") }
            Spacer(Modifier.height(12.dp))
            Actions {
                when {
                    yes && read -> PrimaryButton("Check spelling", { go(journey.spell(page, Random)) })
                    yes -> PrimaryButton(if (end) "Finish set" else if (part != null) "Next character" else "See where it’s used", { act { journey.advance(page, bank) } })
                    else -> PrimaryButton("Review word", { go(page.copy(q = null)) })
                }
                if (!yes && part != null) SecondaryButton("Come back later", { act { journey.advance(page, bank) } })
            }
        }
    }
}
