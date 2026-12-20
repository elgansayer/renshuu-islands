package com.elgansayer.renshuuislands.ui

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.elgansayer.renshuuislands.tts.providers.ProvidersScreen
import com.elgansayer.renshuuislands.ui.ai.CoachScreen
import com.elgansayer.renshuuislands.ui.ai.LabScreen
import com.elgansayer.renshuuislands.ui.course.CourseScreen
import com.elgansayer.renshuuislands.ui.course.openCourseUnit
import com.elgansayer.renshuuislands.ui.exams.ExamsScreen
import com.elgansayer.renshuuislands.ui.words.DictionaryScreen
import com.elgansayer.renshuuislands.ui.words.KanjiScreen

/** Route to the kanji journey on a selection of characters, or on one level's exam mistakes. */
fun kanjiRoute(chars: List<String> = emptyList(), title: String = "", missedLevel: String? = null): String =
    "kanji?chars=${Uri.encode(chars.joinToString(""))}&title=${Uri.encode(title)}&missed=${Uri.encode(missedLevel ?: "")}"

/** Feature screens reached from More and from links between screens. */
fun NavGraphBuilder.extraRoutes(model: AppModel, nav: NavHostController) {
    val back: () -> Unit = { nav.popBackStack() }
    composable("exams") {
        ExamsScreen(
            model, onBack = back,
            onStudyKanji = { chars, title, missed -> nav.navigate(kanjiRoute(chars, title, missed)) },
            // exam.js `course-open`: the suggested unit opens as the course lesson.
            onOpenIsland = { id -> if (openCourseUnit(model, id)) nav.navigate("course") else nav.navigate("island/$id") },
        )
    }
    composable("course") {
        CourseScreen(
            model, onBack = back,
            onOpenIsland = { id -> nav.navigate("island/$id") },
            onOpenKanji = { nav.navigate("kanji") },
            onOpenDictionary = { nav.navigate("dictionary") },
            onOpenExams = { nav.navigate("exams") },
            onPlayFrom = { id -> model.playFrom(id); nav.navigate("player") { launchSingleTop = true } },
        )
    }
    composable("coach") { CoachScreen(model, onBack = back) }
    composable("lab") { LabScreen(model, onBack = back) }
    composable("dictionary") {
        DictionaryScreen(
            model, onBack = back, onOpenIsland = { id -> nav.navigate("island/$id") },
            onOpenCourse = { view -> com.elgansayer.renshuuislands.ui.course.openCourseView(model, view); nav.navigate("course") },
        )
    }
    composable(
        "kanji?chars={chars}&title={title}&missed={missed}",
        arguments = listOf("chars", "title", "missed").map { n -> navArgument(n) { type = NavType.StringType; defaultValue = "" } },
    ) { entry ->
        val a = entry.arguments
        val chars = a?.getString("chars").orEmpty().codePoints().toArray().map { String(Character.toChars(it)) }
        KanjiScreen(model, onBack = back, chars = chars, title = a?.getString("title").orEmpty(), missedLevel = a?.getString("missed")?.takeIf { it.isNotEmpty() })
    }
    composable("providers") { ProvidersScreen(model, onBack = back) }
    composable("listening") { com.elgansayer.renshuuislands.ui.screens.ListeningScreen(model, onBack = back, openLab = { nav.navigate("lab") }) }
}
