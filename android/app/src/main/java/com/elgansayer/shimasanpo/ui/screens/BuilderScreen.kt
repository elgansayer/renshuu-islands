package com.elgansayer.shimasanpo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.backup.BackupException
import com.elgansayer.shimasanpo.core.builder.IslandBuilder
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.theme.Ri
import kotlinx.serialization.json.JsonPrimitive
import com.elgansayer.shimasanpo.ui.theme.Space

@Composable
fun BuilderScreen(model: AppModel, onBack: () -> Unit, openIsland: (String) -> Unit) {
    val s by model.learner.collectAsStateWithLifecycle()
    val t = Ri.c
    var name by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf(s.courseLevel.takeIf { it in IslandBuilder.LEVELS } ?: "N5") }
    var source by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            IconButton(onBack, Modifier.semantics { contentDescription = "Close island builder" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            Kicker("Personal island")
            Heading("Create a personal island", style = MaterialTheme.typography.headlineMedium)
            Text("Write the phrases you wish you’d had in a conversation. You can practise them straight away, with no API key.", color = t.textSecondary)
            OutlinedTextField(name, { name = it.take(120) }, Modifier.fillMaxWidth(), label = { Text("Island name") }, placeholder = { Text("My morning train") }, singleLine = true)
            Text("Level", color = t.textPrimary)
            Choices(IslandBuilder.LEVELS.map { it to it }, level, { level = it })
            Text("Sentences", color = t.textPrimary)
            Text("Use one line per sentence. Separate English, kana and an optional note with a vertical bar | or a tab.", color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
            RiCard(padding = 14.dp) {
                Text("Example", color = t.primary, style = MaterialTheme.typography.labelMedium)
                Text(IslandBuilder.EXAMPLE, color = t.textSecondary)
            }
            OutlinedTextField(
                source, { source = it }, Modifier.fillMaxWidth().heightIn(min = 140.dp),
                label = { Text("English | kana | note") }, placeholder = { Text("I walk. | あるきます。") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            )
            Text("Add spaces between Japanese words to make them separate tiles for sentence practice.", color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
            error?.let { Text(it, color = t.danger, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
            PrimaryButton("Create island", {
                try {
                    val r = IslandBuilder.create(name, level, source, s.customIslands, s.customSentences, java.lang.Long.toString(System.currentTimeMillis(), 36) + "-" + (Math.random() * 1e8).toLong().toString(36))
                    val id = (r.island["id"] as JsonPrimitive).content
                    model.update { st -> st.copy(customIslands = st.customIslands + r.island, customSentences = st.customSentences + r.sentences, activeIslandId = id) }
                    error = null
                    model.toast("Island created.")
                    openIsland(id)
                } catch (e: BackupException) {
                    error = e.message
                }
            }, icon = Icons.Filled.Add)
        }
    }
}
