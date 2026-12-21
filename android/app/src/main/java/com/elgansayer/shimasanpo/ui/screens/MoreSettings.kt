package com.elgansayer.shimasanpo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.BuildConfig
import com.elgansayer.shimasanpo.data.NativeSettings
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.LinkRow
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.WebPages
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.withCourse
import com.elgansayer.shimasanpo.ui.withSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.theme.ThemeMode
import kotlinx.serialization.json.booleanOrNull
import com.elgansayer.shimasanpo.ui.Page

/** Native: the optional daily practice reminder. */
@Composable
private fun ReminderCard(model: AppModel) {
    val native by model.native.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val t = Ri.c
    fun change(f: (com.elgansayer.shimasanpo.data.NativeSettings) -> com.elgansayer.shimasanpo.data.NativeSettings) {
        // The app scope, so leaving the screen cannot drop the save between it and the alarm.
        model.graph.scope.launch {
            model.graph.prefs.update(f)
            com.elgansayer.shimasanpo.notify.Reminders.scheduleDaily(context, model.graph.prefs.current())
        }
    }
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) model.toast("Notifications are off for Shima Sanpo, so the reminder cannot show. You can allow them in Android settings.")
    }
    RiCard {
        Heading("Daily reminder", style = MaterialTheme.typography.titleMedium)
        Toggle("Remind me to practise", native.reminderOn) { on ->
            if (on && android.os.Build.VERSION.SDK_INT >= 33 && !com.elgansayer.shimasanpo.notify.Reminders.canNotify(context)) {
                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            change { it.copy(reminderOn = on) }
        }
        if (native.reminderOn) {
            Choices(
                com.elgansayer.shimasanpo.core.time.ReminderTime.CHOICES.map { it to com.elgansayer.shimasanpo.core.time.ReminderTime.label(it) },
                native.reminderMinute, { m -> change { it.copy(reminderMinute = m) } },
            )
        }
        Text("One notification a day at the time you choose. A fixed time, such as before bed, makes the habit easier. It may arrive a few minutes late.", style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
    }
}

/** A titled group of settings or links. */
@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = Space.md), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = Ri.c.primary)
        content()
    }
}

/** Links in one card, divided by hairlines. */
@Composable
internal fun LinkCard(content: @Composable () -> Unit) {
    RiCard(padding = 0.dp) { content() }
}

@Composable
private fun FieldLabel(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge, color = Ri.c.textPrimary, fontWeight = FontWeight.Medium)

/** The Settings tab: display, voices, practice, audio, reminders, storage, data and about. */
@Composable
fun SettingsScreen(model: AppModel, open: (String) -> Unit) {
    val s by model.learner.collectAsStateWithLifecycle()
    val native by model.native.collectAsStateWithLifecycle()
    val t = Ri.c
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var cacheBytes by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(Unit) { cacheBytes = withContext(Dispatchers.IO) { model.graph.cache.sizeBytes() } }
    val kanji = (s.course["kanji"] as? JsonPrimitive)?.content == "true"

    Page("Settings") {
        Section("Display") { RiCard {
            FieldLabel("Appearance")
            Spacer(Modifier.height(Space.xs))
            val mode = ThemeMode.of(native.themeMode, s.setting("dark")?.booleanOrNull)
            Choices(ThemeMode.entries.map { it to it.label }, mode, { m ->
                scope.launch { model.graph.prefs.update { it.copy(themeMode = m.key) } }
                // The web app has only light and dark; keep its setting in step for backups.
                if (m != ThemeMode.SYSTEM) model.update { it.withSetting("dark", m == ThemeMode.DARK) }
            })
            Spacer(Modifier.height(Space.lg))
            FieldLabel("App text size")
            Text("All words, buttons and menus. Android's own font size applies on top.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(Space.xs))
            Choices(NativeSettings.TEXT_SCALES.map { it to "$it%" }, native.textScale, { v -> scope.launch { model.graph.prefs.update { it.copy(textScale = v) } } })
            Spacer(Modifier.height(Space.lg))
            FieldLabel("Japanese text size")
            Spacer(Modifier.height(Space.xs))
            Choices(listOf(30 to "Small", 44 to "Medium", 56 to "Large", 68 to "Largest"), listOf(30, 44, 56, 68).minBy { kotlin.math.abs(it - s.settingNumber("fontSize")) }, { v -> model.update { it.withSetting("fontSize", v) } })
            Text("Japanese lines, readings and furigana.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = Space.xs, bottom = Space.sm))
            Toggle("Show kanji spelling", kanji) { on -> model.update { it.withCourse("kanji", JsonPrimitive(on)) } }
            Text(
                "Island lines and the Player keep the kana reading underneath. For kana above each kanji (furigana), use Kanji journey's writing settings.",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = Space.sm),
            )
            Toggle("Show romaji", s.settingBool("romaji")) { on -> model.update { it.withSetting("romaji", on) } }
        } }
        Section("Voices") {
            LinkCard {
                LinkRow("Offline voices", "Japanese and English voices on this phone", Icons.Filled.RecordVoiceOver, Ri.c.blue) { open("voices") }
                HorizontalDivider(color = t.borderSubtle)
                LinkRow("Online voices (optional)", "Only with your consent and your own key", Icons.Filled.Cloud, Ri.c.violet) { open("providers") }
            }
        }
        Section("Practice") {
            ReminderCard(model)
            RiCard {
                Toggle("Play the Japanese after answering", s.settingBool("autoAudio")) { on -> model.update { it.withSetting("autoAudio", on) } }
                Toggle("Listen only (no repeating aloud)", s.settingBool("inputOnly")) { on -> model.update { it.withSetting("inputOnly", on) } }
                FieldLabel("Questions per practice round")
                Choices(listOf("2" to "2", "5" to "5", "10" to "10", "continuous" to "Continuous"), s.settingString("practiceRound").ifEmpty { "2" }, { v -> model.update { it.withSetting("practiceRound", v) } })
            }
            com.elgansayer.shimasanpo.ui.lesson.LessonSettingsSection(model)
        }
        Section("Audio") {
            LinkCard {
                LinkRow("Playback routine", "Repeats, pauses, answer time and route", Icons.Filled.Tune, Ri.c.amber) { open("routine") }
                HorizontalDivider(color = t.borderSubtle)
                LinkRow("Offline downloads", "Download audio for whole levels to use without the internet", Icons.Filled.DownloadForOffline, Ri.c.green) { open("offline") }
            }
            RiCard {
                FieldLabel("Speaking speed")
                Choices(listOf(0.7, 0.8, 0.9, 1.0, 1.1).map { it to "${(it * 100).toInt()}%" }, Math.round(s.settingNumber("speed") * 10) / 10.0, { v -> model.update { it.withSetting("speed", v) } })
                Spacer(Modifier.height(Space.sm))
                FieldLabel("Lock screen and notification")
                Choices(listOf("full" to "Show sentences", "private" to "Island and line only"), native.lockScreenText, { v -> scope.launch { model.graph.prefs.update { it.copy(lockScreenText = v) } } })
                Toggle("Announce each phase to TalkBack", native.announcePhases) { on -> scope.launch { model.graph.prefs.update { it.copy(announcePhases = on) } } }
                Text("Playback continues with the screen off. The app never keeps the screen awake.", style = MaterialTheme.typography.bodySmall)
            }
            RiCard {
                Heading("Storage", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Spoken audio is cached so lines replay instantly: " + (if (cacheBytes < 0) "…" else "%.1f MB".format(cacheBytes / 1_048_576.0)) + " used. " +
                        "Offline downloads are kept apart from this cache and its limit.",
                    style = MaterialTheme.typography.bodySmall,
                )
                FieldLabel("Cache limit")
                Choices(listOf(100 to "100 MB", 300 to "300 MB", 1000 to "1 GB"), native.cacheCapMb, { v -> scope.launch { model.graph.prefs.update { it.copy(cacheCapMb = v) }; withContext(Dispatchers.IO) { model.graph.cache.trim() } } })
                SecondaryButton("Clear audio cache", {
                    scope.launch {
                        withContext(Dispatchers.IO) { model.graph.cache.clear() }
                        cacheBytes = withContext(Dispatchers.IO) { model.graph.cache.sizeBytes() }
                        model.toast("Audio cache cleared. Clips in use and offline downloads were kept.")
                    }
                })
            }
        }
        Section("Your data") {
            LinkCard {
                LinkRow("Backup & restore", "Import from the website, export, reset", Icons.Filled.Backup, Ri.c.green) { open("backup") }
                HorizontalDivider(color = t.borderSubtle)
                LinkRow("Privacy policy", "What stays on this phone and what is sent", Icons.Filled.PrivacyTip, Ri.c.amber) {
                    if (!WebPages.open(context, WebPages.PRIVACY)) model.toast("No browser was found. The privacy policy is at ${WebPages.PRIVACY}")
                }
            }
        }
        Section("About") {
            RiCard {
                Text("Shima Sanpo ${BuildConfig.VERSION_NAME}. Course levels N5 to N2 are practice bands for this course, not official JLPT results. Not affiliated with the Japan Foundation or JEES, which run the JLPT.", style = MaterialTheme.typography.bodyMedium, color = t.textPrimary)
                Spacer(Modifier.height(Space.sm))
                Text("Works offline. No account, no tracking, no adverts. Online voices are off unless you turn them on.", style = MaterialTheme.typography.bodySmall)
                Text("Course content from the Renshuu Islands website (${BuildConfig.REFERENCE_COMMIT.take(10)}).", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
