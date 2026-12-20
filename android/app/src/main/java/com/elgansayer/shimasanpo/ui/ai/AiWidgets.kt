package com.elgansayer.shimasanpo.ui.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space
import com.elgansayer.shimasanpo.ui.theme.JA

/** Japanese text is tagged ja-JP so TalkBack reads it with a Japanese voice. */

@Composable
internal fun JaText(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium, color: Color = Ri.c.textPrimary) {
    Text(text, modifier, style = style.copy(localeList = JA), color = color)
}

/** Scrolling page, at most 720 dp wide, with a back button. Works in landscape and at 200% font. */
@Composable
internal fun AiPage(onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            IconButton(onBack, Modifier.semantics { contentDescription = "Back" }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            content()
        }
    }
}

/** A non-clickable card, so headings and controls inside keep their own accessibility nodes. */
@Composable
internal fun AiPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val t = Ri.c
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = t.surface1, border = BorderStroke(1.dp, t.borderSubtle)) {
        Column(Modifier.padding(Space.card), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
internal fun AiNote(label: String, body: String) {
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall, color = Ri.c.textPrimary)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Ri.c.textSecondary)
    }
}

@Composable
internal fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = Ri.c.textSecondary)
}

/**
 * A status line announced politely once per change. Nothing here changes every second, so
 * TalkBack does not repeat itself.
 */
@Composable
internal fun StatusLine(text: String?, modifier: Modifier = Modifier, color: Color = Ri.c.textSecondary) {
    Text(
        text.orEmpty(),
        modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = color,
    )
}
