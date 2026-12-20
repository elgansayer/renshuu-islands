package com.elgansayer.renshuuislands.ui.exams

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elgansayer.renshuuislands.ui.theme.Ri

/** Japanese text tagged ja-JP so fonts pick Japanese glyph forms and TalkBack reads it in Japanese. */
internal fun ja(text: String): AnnotatedString = buildAnnotatedString { withStyle(SpanStyle(localeList = LocaleList("ja-JP"))) { append(text) } }

/** The web `.exam-jp` text: original script, larger than body text. */
@Composable
internal fun ExamJp(text: String, modifier: Modifier = Modifier, bold: Boolean = false) {
    Text(
        ja(text), modifier.fillMaxWidth(),
        style = TextStyle(fontSize = 20.sp, lineHeight = 31.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal),
        color = Ri.c.text,
    )
}

@Composable
internal fun Body(text: String, modifier: Modifier = Modifier, muted: Boolean = false) {
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = if (muted) Ri.c.muted else Ri.c.text)
}

/** Buttons that wrap onto new lines instead of overflowing at large font sizes. */
@Composable
internal fun Actions(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** `<details>`: a 48 dp header that expands; TalkBack hears "expanded"/"collapsed". */
@Composable
internal fun Fold(title: String, modifier: Modifier = Modifier, id: String = title, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(id) { mutableStateOf(false) }
    val t = Ri.c
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, t.border, RoundedCornerShape(14.dp))) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClickLabel = if (open) "Collapse" else "Expand") { open = !open }
                .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = t.text)
            Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = t.muted)
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

internal fun sectionsLine(level: String): String =
    com.elgansayer.renshuuislands.core.exams.ExamCentre.times(level).mapIndexed { i, m ->
        com.elgansayer.renshuuislands.core.exams.ExamCentre.sectionTitle(level, i) + " " + m + " min"
    }.joinToString(" · ")
