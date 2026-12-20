package com.elgansayer.shimasanpo.ui.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.elgansayer.shimasanpo.core.ai.RecognizerChoice
import com.elgansayer.shimasanpo.core.ai.SpeechRules
import com.elgansayer.shimasanpo.ui.AppModel
import com.elgansayer.shimasanpo.ui.SecondaryButton
import com.elgansayer.shimasanpo.ui.theme.JA
import com.elgansayer.shimasanpo.ui.theme.Ri
import com.elgansayer.shimasanpo.ui.theme.Space

/**
 * Mic check for one line (app.js 539 `mic-check`, 641 `micCheck`): listens once in Japanese and
 * says whether the recognised words match [expectedJapanese] (pass the line's speech text,
 * `Sentence.ttsText`). It is not a pronunciation score. On-device recognition is used when the
 * phone has it; otherwise an online recogniser only after the learner agrees. The microphone
 * permission is asked for only when the learner presses the button.
 */
@Composable
fun SpeakingCheck(model: AppModel, expectedJapanese: String, modifier: Modifier = Modifier) {
    val t = Ri.c
    var heard by remember(expectedJapanese) { mutableStateOf<String?>(null) }
    val capture = rememberSpeechCapture(model, CaptureMode.MIC_CHECK) { text ->
        heard = SpeechRules.showable(text)
        SpeechRules.micResult(text, listOf(expectedJapanese))
    }
    val conn = rememberAiConnection(model)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm), itemVerticalAlignment = Alignment.CenterVertically) {
            SecondaryButton(
                if (capture.busy) "Stop listening" else "Mic check", { heard = null; capture.toggle() },
                icon = if (capture.busy) Icons.Filled.Stop else Icons.Filled.Mic, selected = capture.busy,
            )
            if (capture.canDownloadJapanese) SecondaryButton("Get Japanese recognition", { capture.downloadJapanese() })
        }
        StatusLine(capture.status)
        heard?.takeIf { !capture.busy }?.let { kana ->
            Text(
                buildAnnotatedString {
                    append("Heard: ")
                    withStyle(SpanStyle(localeList = JA, color = t.textPrimary)) { append(kana) }
                },
                style = MaterialTheme.typography.bodyMedium, color = t.textSecondary,
            )
        }
        if (capture.probed && capture.choice == RecognizerChoice.NEEDS_CONSENT) OnlineSpeechConsent(conn)
    }
}
