package com.elgansayer.shimasanpo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import com.elgansayer.shimasanpo.ui.EmptyNote
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.IslandArtwork
import com.elgansayer.shimasanpo.ui.Kicker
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Kicker("Shima Sanpo")
                Heading("Your islands", style = MaterialTheme.typography.headlineMedium)
                ContinueCard(model, content, s, openIsland, openPlayer)
                Choices(
                    listOf("N5", "N4", "N3", "N2").map { it to it } + ("mine" to "My islands"),
                    tab,
                    { v -> tab = v; if (v != "mine") model.update { it.withSetting("levelFilter", v) } },
                )
                if (tab != "mine") Text(STAGES[tab] ?: "", color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth(),
                    label = { Text("Find an island or a sentence") }, singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                )
                if (tab == "mine") SecondaryButton("New island", openBuilder, icon = Icons.Filled.Add)
            }
        }
        if (lineHits.isNotEmpty()) {
            item { Text("Sentences", Modifier.widthIn(max = 860.dp).fillMaxWidth(), style = MaterialTheme.typography.titleSmall, color = t.textPrimary) }
            items(lineHits.take(12), key = { "line-" + it.id }) { l ->
                RiCard(Modifier.widthIn(max = 860.dp), onClick = { openIsland(l.islandId) }, padding = 14.dp) {
                    Text(l.kana, color = t.textPrimary)
                    Text(l.english, color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (active.isEmpty() && skipped.isEmpty()) item {
            EmptyNote(if (tab == "mine" && q.isEmpty()) "You have no personal islands yet. Create one with the phrases you wish you'd had." else "No islands match that search.")
        }
        items(active, key = { it.id }) { island ->
            IslandRow(content, s, island, Modifier.widthIn(max = 860.dp)) { openIsland(island.id) }
        }
        if (skipped.isNotEmpty()) {
            item {
                Row(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Skipped islands · ${skipped.size}", Modifier.weight(1f), color = t.textSecondary)
                    QuietButton(if (showSkipped) "Hide" else "Show", { showSkipped = !showSkipped })
                }
            }
            if (showSkipped) items(skipped, key = { "skip-" + it.id }) { island ->
                Row(Modifier.widthIn(max = 860.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(island.name, Modifier.weight(1f), color = t.textSecondary)
                    QuietButton("Bring back", { model.update { it.retire(island.id, false) } })
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ContinueCard(model: AppModel, content: ContentStore, s: UserState, openIsland: (String) -> Unit, openPlayer: () -> Unit) {
    val t = Ri.c
    val bookmark = content.line(s, s.walk.id)
    val island = bookmark?.let { content.island(it.islandId) ?: s.islands.firstOrNull { i -> i.id == it.islandId } }
    RiCard(highlighted = bookmark != null) {
        if (bookmark == null || island == null) {
            Text("Start listening", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
            Text("Guided bilingual practice plays each line in Japanese, gives you the meaning, waits for your answer, then plays the Japanese again.", color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            val first = content.courseIslands.firstOrNull { it.level == s.courseLevel } ?: content.courseIslands.first()
            PrimaryButton("Start ${first.level} · ${first.name}", { model.playFrom(content.builtinLines(first.id).first().id); openPlayer() }, icon = Icons.Filled.PlayArrow)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IslandArtwork(islandColor(island.color, island.level), island.level, Modifier.size(72.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (s.walk.done) "End of playlist" else "Continue where you stopped", style = MaterialTheme.typography.labelMedium, color = t.primary)
                    Text(island.name, style = MaterialTheme.typography.titleMedium, color = t.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val n = content.linesOf(s, island.id).indexOfFirst { it.id == bookmark.id } + 1
                    Text("${island.level} · Line $n · ${bookmark.english}", style = MaterialTheme.typography.bodySmall, color = t.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(if (s.walk.done) "Open player" else "Resume audio", {
                    if (!s.walk.done) model.player.start(null, null, true)
                    openPlayer()
                }, icon = Icons.Filled.PlayArrow)
                SecondaryButton("Open island", { openIsland(island.id) })
            }
        }
    }
}

@Composable
fun IslandRow(content: ContentStore, s: UserState, island: Island, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = Ri.c
    val st = remember(island.id, s.progress, s.passes) { stats(content, s, island.id) }
    val current = s.activeIslandId == island.id
    RiCard(modifier, onClick = onClick, highlighted = current, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IslandArtwork(islandColor(island.color, island.level), island.level, Modifier.size(width = 96.dp, height = 64.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(if (island.custom) "${island.level} · your island" else island.level, accent = current)
                    island.number?.takeIf { it > 0 }?.let { Text("Island $it", style = MaterialTheme.typography.bodySmall, color = t.textSecondary) }
                }
                Text(island.name, style = MaterialTheme.typography.titleSmall, color = t.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(island.kana, style = MaterialTheme.typography.bodySmall, color = t.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${st.heard} / ${st.total} heard · ${st.known} known", style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
                Spacer(Modifier.height(4.dp))
                Meter(if (st.total == 0) 0f else st.heard.toFloat() / st.total, label = "${st.heard} of ${st.total} lines heard")
            }
        }
    }
}

