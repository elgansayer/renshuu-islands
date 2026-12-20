package com.elgansayer.renshuuislands.ui.course

import com.elgansayer.renshuuislands.ui.AppModel

/**
 * atlas.js:146 `suggest(level, text, weak)` for other screens (exam.js:212 results): up to three
 * course units at [level] as (unit id, island name). A unit id is also its island id, so it opens
 * with `island/{id}`, or as the course lesson with [openCourseUnit] and then [CourseScreen].
 */
fun courseSuggestions(model: AppModel, level: String, text: String, weak: String?): List<Pair<String, String>> {
    val content = model.ready.value?.content ?: return emptyList()
    val atlas = CourseData.atlas(CourseData.journey(content))
    return atlas.suggest(model.learner.value, level, text, weak, model.today()).map { it.id to it.name }
}

/**
 * `course-open` from outside the course (exam results, dictionary): saves the unit's lesson as the
 * course view, so a [CourseScreen] opened next shows it. False for an unknown unit id.
 */
fun openCourseUnit(model: AppModel, unitId: String): Boolean {
    val content = model.ready.value?.content ?: return false
    val journey = CourseData.journey(content)
    if (journey.book.unit(unitId) == null) return false
    val day = model.today()
    model.preview.stop()
    model.update { s -> journey.handle(s, "open", unitId, day)?.state ?: s }
    return true
}

/** `course-map` / `course-words` from outside the course: saves that course view for [CourseScreen]. */
fun openCourseView(model: AppModel, action: String) {
    val content = model.ready.value?.content ?: return
    val journey = CourseData.journey(content)
    val day = model.today()
    model.update { s -> journey.handle(s, action, "", day)?.state ?: s }
}
