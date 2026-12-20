package com.elgansayer.shimasanpo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.content.Island
import com.elgansayer.shimasanpo.core.content.Sentence
import com.elgansayer.shimasanpo.core.progress.Progress
import com.elgansayer.shimasanpo.data.ContentStore
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.EmptyState
import com.elgansayer.shimasanpo.ui.LevelTag
import com.elgansayer.shimasanpo.ui.ScreenHeader
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.IslandArtwork
import com.elgansayer.shimasanpo.ui.Meter
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.QuietButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.Tag
import com.elgansayer.shimasanpo.ui.islandColor
import com.elgansayer.shimasanpo.ui.line
import com.elgansayer.shimasanpo.ui.linesOf
import com.elgansayer.shimasanpo.ui.retire
import com.elgansayer.shimasanpo.ui.theme.JA
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.withSetting
import com.elgansayer.shimasanpo.ui.theme.Space

private val STAGES = mapOf("N5" to "First conversations", "N4" to "Everyday plans", "N3" to "Connected stories", "N2" to "Opinions & inference")

data class IslandStats(val heard: Int, val known: Int, val total: Int)

fun stats(content: ContentStore, s: UserState, islandId: String): IslandStats {
    val lines = content.linesOf(s, islandId)
    var heard = 0; var known = 0
    for (l in lines) {
        val r = s.progress.records[l.id]
        if ((s.passes[l.id] ?: 0) > 0 || (r?.listens ?: 0) > 0) heard++
        if (r != null && Progress.status(r).known) known++
    }
    return IslandStats(heard, known, lines.size)
}

@Composable
fun IslandsScreen(model: AppModel, openIsland: (String) -> Unit, openPlayer: () -> Unit, openBuilder: () -> Unit) {
    val ready by model.ready.collectAsStateWithLifecycle()
    val s by model.learner.collectAsStateWithLifecycle()
    val content = ready?.content ?: return
    val t = Ri.c
    val filter = s.settingString("levelFilter").ifEmpty { "all" }
    var tab by rememberSaveable { mutableStateOf(if (filter == "all") s.courseLevel else filter) }
    var query by rememberSaveable { mutableStateOf("") }
    var lineHits by remember { mutableStateOf<List<Sentence>>(emptyList()) }
    LaunchedEffect(query) {
        lineHits = if (query.trim().length >= 2) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { content.searchLines(query.trim(), 30) } else emptyList()
    }
    val retired = s.retired
    val islands: List<Island> = remember(tab, s.customIslands, content) {
        if (tab == "mine") s.islands else content.courseIslands.filter { it.level == tab }
    }
    val q = ContentStore.fold(query.trim())
    val shown = if (q.isEmpty()) islands else (content.courseIslands + s.islands).filter {
        ContentStore.fold(it.name + " " + it.kana + " " + it.description + " " + (it.topic ?: "") + " " + (it.grammar ?: "")).contains(q)
    }
    val (active, skipped) = shown.partition { it.id !in retired }
    var showSkipped by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Space.gutter, vertical = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(Modifier.widthIn(max = MAX).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                ScreenHeader("Your islands")
                ContinueCard(model, content, s, openIsland, openPlayer)
                Choices(
                    listOf("N5", "N4", "N3", "N2").map { it to it } + ("mine" to "My islands"),
                    tab,
                    { v -> tab = v; if (v != "mine") model.update { it.withSetting("levelFilter", v) } },
                )
                if (tab != "mine") Text(STAGES[tab] ?: "", color = t.textSecondary, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth(),
                    label = { Text("Find an island or a sentence", maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                )
                if (tab == "mine") SecondaryButton("New island", openBuilder, Modifier.fillMaxWidth(), icon = Icons.Filled.Add)
            }
        }
        if (lineHits.isNotEmpty()) {
            item { Heading("Sentences", Modifier.widthIn(max = MAX).fillMaxWidth().padding(top = Space.sm), style = MaterialTheme.typography.titleMedium) }
            items(lineHits.take(12), key = { "line-" + it.id }) { l ->
                RiCard(Modifier.widthIn(max = MAX), onClick = { openIsland(l.islandId) }) {
                    Text(l.kana, style = Ri.jp.inline, color = t.textPrimary)
                    Text(l.english, style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                }
            }
            item { Heading("Islands", Modifier.widthIn(max = MAX).fillMaxWidth().padding(top = Space.sm), style = MaterialTheme.typography.titleMedium) }
        }
        if (active.isEmpty() && skipped.isEmpty()) item {
            if (tab == "mine" && q.isEmpty()) EmptyState(
                Icons.Filled.Landscape, "No personal islands yet", modifier = Modifier.widthIn(max = MAX),
                body = "Create one with the phrases you wish you'd had.",
            )
            else EmptyState(Icons.Filled.SearchOff, "No islands match that search", modifier = Modifier.widthIn(max = MAX), body = "Try part of a word, the English meaning or another level.")
        }
        items(active, key = { it.id }) { island ->
            IslandRow(content, s, island, Modifier.widthIn(max = MAX)) { openIsland(island.id) }
        }
        if (skipped.isNotEmpty()) {
            item {
                Row(Modifier.widthIn(max = MAX).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Skipped islands · ${skipped.size}", Modifier.weight(1f), color = t.textSecondary)
                    QuietButton(if (showSkipped) "Hide" else "Show", { showSkipped = !showSkipped })
                }
            }
            if (showSkipped) items(skipped, key = { "skip-" + it.id }) { island ->
                Row(Modifier.widthIn(max = MAX).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(island.name, Modifier.weight(1f), color = t.textSecondary)
                    QuietButton("Bring back", { model.update { it.retire(island.id, false) } })
                }
            }
        }
        item { Spacer(Modifier.height(Space.xl)) }
    }
}

private val MAX = 720.dp

@Composable
private fun ContinueCard(model: AppModel, content: ContentStore, s: UserState, openIsland: (String) -> Unit, openPlayer: () -> Unit) {
    val t = Ri.c
    val bookmark = content.line(s, s.walk.id)
    val island = bookmark?.let { content.island(it.islandId) ?: s.islands.firstOrNull { i -> i.id == it.islandId } }
    RiCard(highlighted = bookmark != null) {
        if (bookmark == null || island == null) {
            Text("Start listening", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            Text("Guided bilingual practice plays each line in Japanese, gives you the meaning, waits for your answer, then plays the Japanese again.", color = t.textSecondary, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(Space.md))
            val first = content.courseIslands.firstOrNull { it.level == s.courseLevel } ?: content.courseIslands.first()
            PrimaryButton("Start ${first.level} · ${first.name}", { model.playFrom(content.builtinLines(first.id).first().id); openPlayer() }, Modifier.fillMaxWidth(), icon = Icons.Filled.PlayArrow)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IslandArtwork(islandColor(island.color, island.level), island.level, Modifier.size(72.dp))
                Spacer(Modifier.width(Space.md))
                Column(Modifier.weight(1f)) {
                    Text(if (s.walk.done) "End of playlist" else "Continue", style = MaterialTheme.typography.labelLarge, color = t.primary)
                    Text(island.name, style = MaterialTheme.typography.titleMedium, color = t.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val n = content.linesOf(s, island.id).indexOfFirst { it.id == bookmark.id } + 1
                    Text("${island.level} · Line $n · ${bookmark.english}", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(Space.md))
            val resume = if (s.walk.done) "Open player" else "Resume audio"
            val onResume = {
                if (!s.walk.done) model.player.start(null, null, true)
                openPlayer()
            }
            PrimaryButton(resume, onResume, Modifier.fillMaxWidth(), icon = Icons.Filled.PlayArrow)
            Spacer(Modifier.height(Space.sm))
            SecondaryButton("Open island", { openIsland(island.id) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun IslandRow(content: ContentStore, s: UserState, island: Island, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = Ri.c
    val st = remember(island.id, s.progress, s.passes) { stats(content, s, island.id) }
    val current = s.activeIslandId == island.id
    RiCard(modifier, onClick = onClick, highlighted = current) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IslandArtwork(islandColor(island.color, island.level), island.level, Modifier.size(width = 96.dp, height = 64.dp))
            Spacer(Modifier.width(Space.md))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    LevelTag(if (island.custom) "mine" else island.level, if (island.custom) "${island.level} · your island" else island.level)
                    island.number?.takeIf { it > 0 }?.let { Text("Island $it", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary) }
                }
                Text(island.name, style = MaterialTheme.typography.titleMedium, color = t.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(island.kana, style = MaterialTheme.typography.bodyLarge.copy(localeList = JA), color = t.reading, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${st.heard} / ${st.total} heard · ${st.known} known", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
                Spacer(Modifier.height(Space.sm))
                Meter(if (st.total == 0) 0f else st.heard.toFloat() / st.total, color = t.level(if (island.custom) "mine" else island.level).fg, label = "${st.heard} of ${st.total} lines heard")
            }
        }
    }
}

