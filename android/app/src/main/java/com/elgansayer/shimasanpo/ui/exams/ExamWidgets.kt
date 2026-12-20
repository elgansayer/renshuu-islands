package com.elgansayer.shimasanpo.ui.exams

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.core.exams.ExamCentre
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.theme.Radius
import com.elgansayer.shimasanpo.ui.theme.JA

/** Japanese text tagged ja-JP so fonts pick Japanese glyph forms and TalkBack reads it in Japanese. */
internal fun ja(text: String): AnnotatedString = buildAnnotatedString { withStyle(SpanStyle(localeList = JA)) { append(text) } }

/**
 * The web `.exam-jp` text: original script in the Japanese reading style, larger than body text, that
 * follows the learner's Japanese text size.
 */
@Composable
internal fun ExamJp(text: String, modifier: Modifier = Modifier, bold: Boolean = false) {
    Text(
        ja(text), modifier.fillMaxWidth(),
        style = Ri.jp.body.copy(fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal),
        color = Ri.c.textPrimary,
    )
}

@Composable
internal fun Body(text: String, modifier: Modifier = Modifier, muted: Boolean = false) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = if (muted) Ri.c.textSecondary else Ri.c.textPrimary)
}

/** Buttons that wrap onto new lines instead of overflowing at large font sizes. */
@Composable
internal fun Actions(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) { content() }
}

/** `<details>`: a 48 dp header that expands; TalkBack hears "expanded"/"collapsed". */
@Composable
internal fun Fold(title: String, modifier: Modifier = Modifier, id: String = title, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(id) { mutableStateOf(false) }
    val t = Ri.c
    Column(modifier.fillMaxWidth().clip(Radius.md).border(1.dp, t.borderSubtle, Radius.md)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = if (open) "Collapse" else "Expand") { open = !open }
                .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
                .padding(horizontal = Space.lg, vertical = Space.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = t.textPrimary)
            Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = t.textSecondary)
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = Space.lg, end = Space.lg, bottom = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm), content = content)
    }
}

/** A level's sections and their minutes as a short list, one section to a row; TalkBack reads each row as one. */
@Composable
internal fun SectionTimes(level: String) {
    val t = Ri.c
    Column(Modifier.fillMaxWidth()) {
        ExamCentre.times(level).forEachIndexed { i, m ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = Space.xs).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                Text(ExamCentre.sectionTitle(level, i), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = t.textPrimary)
                Text("$m min", style = MaterialTheme.typography.bodyLarge, color = t.textSecondary)
            }
        }
    }
}
