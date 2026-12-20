package com.elgansayer.shimasanpo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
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
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.JA
import com.elgansayer.shimasanpo.ui.words.Jp
import kotlinx.serialization.json.JsonPrimitive
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.Page

@Composable
fun BuilderScreen(model: AppModel, onBack: () -> Unit, openIsland: (String) -> Unit) {
    val s by model.learner.collectAsStateWithLifecycle()
    val t = Ri.c
    var name by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf(s.courseLevel.takeIf { it in IslandBuilder.LEVELS } ?: "N5") }
    var source by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Page("New personal island", onBack, backLabel = "Close island builder") {
        Text(
            "Write the phrases you wish you’d had in a conversation. You can practise them straight away, with no API key.",
            style = MaterialTheme.typography.bodyLarge, color = t.textSecondary,
        )
        OutlinedTextField(name, { name = it.take(120) }, Modifier.fillMaxWidth(), label = { Text("Island name") }, placeholder = { Text("My morning train") }, singleLine = true)
        Column(Modifier.padding(top = Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Heading("Level", style = MaterialTheme.typography.titleMedium)
            Choices(IslandBuilder.LEVELS.map { it to it }, level, { level = it })
        }
        Column(Modifier.padding(top = Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Heading("Sentences", style = MaterialTheme.typography.titleMedium)
            Text(
                "Use one line per sentence. Separate English, kana and an optional note with a vertical bar | or a tab.",
                style = MaterialTheme.typography.bodyLarge, color = t.textSecondary,
            )
            RiCard {
                Text("Example", style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
                Spacer(Modifier.height(Space.xs))
                IslandBuilder.EXAMPLE.lines().forEach { Jp(it, style = MaterialTheme.typography.bodyLarge) }
            }
            OutlinedTextField(
                source, { source = it }, Modifier.fillMaxWidth().heightIn(min = 140.dp),
                textStyle = LocalTextStyle.current.copy(localeList = JA),
                label = { Text("English | kana | note") },
                placeholder = { Text("I walk. | あるきます。", style = LocalTextStyle.current.copy(localeList = JA)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            )
            Text("Add spaces between Japanese words to make them separate tiles for sentence practice.", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
        }
        error?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = t.danger, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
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
        }, Modifier.fillMaxWidth().padding(top = Space.md), icon = Icons.Filled.Add)
    }
}
