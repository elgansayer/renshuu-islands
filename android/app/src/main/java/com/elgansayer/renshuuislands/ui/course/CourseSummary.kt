package com.elgansayer.renshuuislands.ui.course

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elgansayer.renshuuislands.ui.AppModel
import com.elgansayer.renshuuislands.ui.Heading
import com.elgansayer.renshuuislands.ui.Kicker
import com.elgansayer.renshuuislands.ui.PrimaryButton
import com.elgansayer.renshuuislands.ui.RiCard
import com.elgansayer.renshuuislands.ui.words.Expandable

/**
 * journey.js:108 `summary()` for the Progress screen: islands passed and skipped, island skills
 * (atlas.js `skillSummary`), lines heard and covered, checkpoints and first attempts by skill.
 */
@Composable
fun CourseSummary(model: AppModel, onOpenCourse: () -> Unit) {
    val ready by model.ready.collectAsStateWithLifecycle()
    val content = ready?.content ?: return
    val s by model.learner.collectAsStateWithLifecycle()
    val j = remember(content) { CourseData.journey(content) }
    val atlas = remember(j) { CourseData.atlas(j) }
    val c = remember(s.course) { j.course(s) }
    val book = j.book
    val day = model.today()
    val done = book.units.count { c.passed[it.id] != null }
    val skipped = book.units.count { j.retired(c, it.id) && c.passed[it.id] == null }
    val total = book.coreIds.size
    val heard = book.coreIds.count { (s.progress.records[it]?.listens ?: 0) > 0 }
    val covered = book.coreIds.count { it in c.seenSet || j.known(s, it) }
    val u = j.next(c)
    RiCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Kicker("N5 to N2 · Islands")
            Heading("$done ${if (done == 1) "island" else "islands"} passed · $skipped skipped")
            PrimaryButton("Island map", onOpenCourse)
            Heading("Island skills", style = MaterialTheme.typography.titleMedium)
            Para(atlas.totals(s, c).joinToString(" · ") { (tag, n) -> "$n $tag" })
            Para(atlas.skillLine(c))
            Expandable("How an island moves up", false) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Para("Familiar means you’ve started or used support. Understood requires the reading and listening checks without a transcript. Retained requires another unaided pass on a later day. A miss puts the island back into practice.")
                    Para("Active adds a self-rated spoken retelling on a later day. Mastered combines retention, two separate days of successful retelling and an unscripted follow-up. Speaking is self-assessed. Already known is your choice and gives no test credit.")
                }
            }
            for (l in book.levels) {
                val list = book.group(l)
                Small("$l · ${list.count { j.covered(c, it) }} / ${list.size} islands covered")
            }
            Para("${count(heard)} / ${count(total)} lines heard · ${count(covered)} / ${count(total)} lines covered · Personal replies · ${c.spoken.size}")
            Para("Islands passed without listening text · ${book.units.count { c.passed[it.id]?.audio == true }}")
            Para((if (u != null) "Up next in ${c.level} · ${u.name}" else "${c.level} islands covered") + " · ${j.reviews(s, c, day).size} due for review")
            for (l in book.levels) c.scores[l]?.let { sc ->
                Para("$l checkpoint · ${sc.correct}/6 · ${if (sc.independent) "without listening text" else "with listening text"} · ${sc.date}")
            }
            Expandable("First attempts by skill", false) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Para("Only your first answer to each course question counts here. Listening with text appears separately. Repeat the questions as often as you like.")
                    for (f in j.firstScores(c)) {
                        Heading(f.level, style = MaterialTheme.typography.titleSmall)
                        Small("${f.active} active in speech · ${f.retained} retained · ${f.needs} need practice")
                        for ((kind, right, n) in f.kinds) Small("$kind · $right / $n")
                    }
                }
            }
            Para("Passing both questions completes an island. Choosing “I know this” sets it aside. Neither changes your checked listening count.", muted = true)
        }
    }
}
