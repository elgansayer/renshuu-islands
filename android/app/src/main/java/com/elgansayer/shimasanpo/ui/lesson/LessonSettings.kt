package com.elgansayer.shimasanpo.ui.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.shimasanpo.core.backup.UserState
import com.elgansayer.shimasanpo.core.lesson.LessonRules
import com.elgansayer.shimasanpo.core.lesson.Stage
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.Choices
import com.elgansayer.shimasanpo.ui.RiCard
import com.elgansayer.shimasanpo.ui.screens.Toggle
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.words.Picker

/**
 * Settings-screen card for the three island lesson settings, saved in the web's JSON shape:
 * `spacing` (app.js:632 "Space between words"), `deckFocus` and `sessionSize` (app.js:497
 * `learningControls`).
 */
@Composable
fun LessonSettingsSection(model: AppModel) {
    val s by model.learner.collectAsStateWithLifecycle()
    val t = Ri.c
    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text("Island lessons", style = MaterialTheme.typography.titleSmall, color = t.textPrimary, modifier = Modifier.semantics { heading() })
            Toggle("Space between words", LessonRules.spacing(s)) { on -> model.update { LessonRules.withSetting(it, "spacing", on) } }
            Text("Sentence set", color = t.textPrimary)
            Choices(LessonRules.DECK_FOCUS, LessonRules.deckFocus(s), { v -> model.update { LessonRules.withDeckSetting(it, "deckFocus", v) } }, Modifier.semantics { selectableGroup() })
            Text("Session", color = t.textPrimary)
            Choices(LessonRules.SESSION_SIZE, LessonRules.sessionSize(s), { v -> model.update { LessonRules.withDeckSetting(it, "sessionSize", v) } }, Modifier.semantics { selectableGroup() })
            Text(
                "The sentence set chooses which lines Study, Recall and Practice use. Parked lines stay in Known only and in All. " +
                    "The session is how many lines Study plays and Recall asks before stopping.",
                style = MaterialTheme.typography.bodyMedium, color = t.textSecondary,
            )
        }
    }
}

/**
 * The Study tab's "Study choices" (app.js:497 `learningControls`): session, sentence set, level and
 * "Just listen for meaning". [onDeckChange] runs after a deck setting changes (the web stops
 * playback and restarts the Study, Recall and Practice positions, app.js:823-828); [onStop] after
 * "Just listen for meaning" changes (playback stops, positions stay).
 */
@Composable
fun LearningControls(model: AppModel, s: UserState, onDeckChange: () -> Unit, onStop: () -> Unit) {
    val t = Ri.c
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Picker("Session", LessonRules.SESSION_SIZE, LessonRules.sessionSize(s), { v ->
            model.update { LessonRules.withDeckSetting(it, "sessionSize", v) }; onDeckChange()
        }, Modifier.fillMaxWidth())
        Picker("Sentence set", LessonRules.DECK_FOCUS, LessonRules.deckFocus(s), { v ->
            model.update { LessonRules.withDeckSetting(it, "deckFocus", v) }; onDeckChange()
        }, Modifier.fillMaxWidth())
        Picker("Level", LessonRules.LEVELS, LessonRules.levelFilter(s), { v ->
            model.update { LessonRules.withDeckSetting(it, "levelFilter", v) }; onDeckChange()
        }, Modifier.fillMaxWidth())
        Toggle("Just listen for meaning", s.settingBool("inputOnly")) { on ->
            model.update { LessonRules.withSetting(it, "inputOnly", on) }; onStop()
        }
        Text("Speaking and tests are optional.", style = MaterialTheme.typography.bodyMedium, color = t.textSecondary)
    }
}

/** app.js:467 `stagePicker`: Study / Listen / Known only, a single choice saved as `listeningStage`. */
@Composable
fun StagePicker(stage: Int, onStage: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text("Listening stage", style = MaterialTheme.typography.labelLarge, color = Ri.c.textSecondary)
        Choices(Stage.entries.map { it.value to "${it.value} · ${it.label}" }, stage, onStage, Modifier.semantics { selectableGroup() })
    }
}

/** Above this font scale, [EqualButtons] always stack. */
private const val SIDE_BY_SIDE_MAX_FONT_SCALE = 1.3f

/**
 * Two or three related buttons at equal width, in a column of bounded width. They sit side by side
 * when every label fits its share on one line; otherwise, and always above a 1.3 font scale, they
 * stack full width, so no label is squeezed or broken mid-word.
 */
@Composable
internal fun EqualButtons(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val stack = LocalDensity.current.fontScale > SIDE_BY_SIDE_MAX_FONT_SCALE
    Layout(content, modifier.fillMaxWidth()) { items, constraints ->
        val gap = Space.sm.roundToPx()
        val width = constraints.maxWidth
        val share = if (items.isEmpty()) width else (width - gap * (items.size - 1)) / items.size
        val side = !stack && items.all { it.maxIntrinsicWidth(Constraints.Infinity) <= share }
        val each = if (side) share else width
        val placed = items.map { it.measure(Constraints(minWidth = each, maxWidth = each, maxHeight = constraints.maxHeight)) }
        val gaps = gap * (placed.size - 1).coerceAtLeast(0)
        val height = if (side) placed.maxOfOrNull { it.height } ?: 0 else placed.sumOf { it.height } + gaps
        layout(width, height) {
            var x = 0
            var y = 0
            for (p in placed) {
                p.place(x, y)
                if (side) x += each + gap else y += p.height + gap
            }
        }
    }
}
