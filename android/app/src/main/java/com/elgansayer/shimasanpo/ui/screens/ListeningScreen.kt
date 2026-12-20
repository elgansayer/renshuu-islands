package com.elgansayer.shimasanpo.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.progress.ListeningLog
import com.elgansayer.shimasanpo.core.progress.ListeningSession
import com.elgansayer.shimasanpo.notify.Reminders
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.Heading
import com.elgansayer.shimasanpo.ui.Kicker
import com.elgansayer.shimasanpo.ui.PrimaryButton
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.words.plural
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.elgansayer.shimasanpo.ui.theme.Space

/**
 * Native: timed listening to real Japanese made for native speakers, in another app, then a
 * self-rating of how much was understood. The timer lives in native preferences and an inexact
 * alarm, so it keeps running while a video or podcast app is in front.
 */
@Composable
fun ListeningScreen(model: AppModel, onBack: () -> Unit, openLab: () -> Unit) {
    val s by model.learner.collectAsStateWithLifecycle()
    val native by model.native.collectAsStateWithLifecycle()
    val context = LocalContext.current.applicationContext
    val t = Ri.c
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Rating step: the minutes to log, or null when not rating.
    var rating by rememberSaveable { mutableStateOf<Int?>(null) }
    var understood by rememberSaveable { mutableStateOf<Int?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableIntStateOf(native.listeningMinutes.takeIf { it in ListeningLog.MINUTE_CHOICES } ?: 5) }
    val endsAt = native.listeningEndsAt
    val running = endsAt > 0 && now < endsAt
    val finished = endsAt in 1..now
    // Allowed after the timer started: post the countdown that could not be shown before.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) model.graph.scope.launch {
            val end = model.graph.prefs.current().listeningEndsAt
            if (end > System.currentTimeMillis()) Reminders.scheduleListening(context, end)
        }
    }

    LaunchedEffect(endsAt) {
        while (endsAt > 0) { now = System.currentTimeMillis(); if (now >= endsAt) break; delay(1000) }
    }
    LaunchedEffect(finished) { if (finished && rating == null) rating = native.listeningMinutes }

    // The app scope, so leaving the screen at once cannot drop the saved end time behind the alarm.
    fun setTimer(endAt: Long, m: Int) {
        model.graph.scope.launch {
            model.graph.prefs.update { it.copy(listeningEndsAt = endAt, listeningMinutes = m) }
            Reminders.scheduleListening(context, endAt)
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            IconButton(onBack, Modifier.semantics { contentDescription = "Back" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            Kicker("Native listening")
            Heading("Real Japanese, a few minutes at a time.", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Choose a video or podcast made for native speakers on a topic you enjoy, not a learner dialogue. " +
                    "Set the timer, listen in your video or podcast app, and catch as much as you can. Twice a day works well. " +
                    "At first you may only catch single words. That is normal; note how much you understood and watch it grow.",
                color = t.textSecondary,
            )
            SecondaryButton("Prepare first: a primer from the transcript (Lab)", openLab)

            RiCard {
                val r = rating
                when {
                    r != null -> {
                        Text("How much did you understand?", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                        Text("$r ${plural(r, "minute", "minutes")}", color = t.textSecondary)
                        Choices(ListeningLog.LEVELS.indices.map { it to ListeningLog.LEVELS[it] }, understood ?: -1, { understood = it })
                        OutlinedTextField(
                            note, { note = it.take(ListeningLog.NOTE_MAX) }, Modifier.fillMaxWidth(),
                            label = { Text("What did you listen to? (optional)") },
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton("Save", {
                                val u = understood ?: return@PrimaryButton
                                model.update { st -> ListeningLog.add(st, ListeningSession(model.today(), r, u, note)) }
                                model.toast("Logged $r minutes of listening.")
                                rating = null; understood = null; note = ""
                                setTimer(0L, native.listeningMinutes)
                            }, enabled = understood != null)
                            SecondaryButton("Discard", { rating = null; understood = null; note = ""; setTimer(0L, native.listeningMinutes) })
                        }
                    }
                    running -> {
                        val left = ((endsAt - now) / 1000).coerceAtLeast(0)
                        Text("Listening", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                        Text(
                            "%d:%02d left".format(left / 60, left % 60),
                            Modifier.clearAndSetSemantics { contentDescription = "${(left + 59) / 60} minutes left" },
                            style = MaterialTheme.typography.displaySmall, color = t.primary,
                        )
                        Text("You can switch to your video or podcast app. The notification shows the time left; its alert can come a few minutes late.", color = t.textSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton("Stop and rate", {
                                val spent = (native.listeningMinutes * 60_000L - (endsAt - now)).coerceAtLeast(60_000L)
                                rating = ((spent + 30_000L) / 60_000L).toInt().coerceIn(1, ListeningLog.MAX_MINUTES)
                                setTimer(0L, native.listeningMinutes)
                            })
                            SecondaryButton("Cancel", { setTimer(0L, native.listeningMinutes) })
                        }
                    }
                    else -> {
                        Text("Timer", style = MaterialTheme.typography.titleMedium, color = t.textPrimary)
                        Choices(ListeningLog.MINUTE_CHOICES.map { it to "$it min" }, minutes, { minutes = it })
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton("Start", {
                                if (Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(context)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                now = System.currentTimeMillis()
                                setTimer(now + minutes * 60_000L, minutes)
                            })
                            SecondaryButton("Log without the timer", { rating = minutes })
                        }
                    }
                }
            }

            if (s.listening.isNotEmpty()) {
                val trend = remember(s.listening, model.today()) { ListeningLog.trend(s.listening, model.today()) }
                Heading("Your listening")
                Text("This week: ${trend.sessionsThisWeek} ${plural(trend.sessionsThisWeek, "session", "sessions")}, ${trend.minutesThisWeek} ${plural(trend.minutesThisWeek, "minute", "minutes")}.", color = t.textPrimary)
                trend.recent?.let { recent ->
                    Text(
                        (minOf(ListeningLog.WINDOW, s.listening.size).let { n -> if (n == 1) "Last session" else "Last $n sessions" }) + ": ${ListeningLog.label(recent).lowercase()}" +
                            (trend.earlier?.let { "; the ${ListeningLog.WINDOW} before: ${ListeningLog.label(it).lowercase()}" } ?: "") + ".",
                        color = t.textSecondary,
                    )
                }
                Text("These are your own ratings, not a test score.", style = MaterialTheme.typography.bodySmall, color = t.textSecondary)
                s.listening.takeLast(10).reversed().forEach { e ->
                    Column(Modifier.semantics(mergeDescendants = true) { }) {
                        Text("${e.day} · ${e.minutes} min · ${ListeningLog.LEVELS[e.understood]}", color = t.textPrimary)
                        if (e.note.isNotEmpty()) Text(e.note, color = t.textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
