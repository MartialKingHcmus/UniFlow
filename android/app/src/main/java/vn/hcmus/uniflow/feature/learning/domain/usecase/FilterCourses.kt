package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.CourseSummary

/**
 * Filters courses by matching [query] against course title or code.
 * Diacritic-sensitive queries match exact Vietnamese marks (case-insensitive);
 * unaccented queries match folded Vietnamese text so both input styles work.
 */
fun filterCourses(
    courses: List<CourseSummary>,
    query: String,
): List<CourseSummary> {
    if (query.isBlank()) return courses
    return courses.filter { summary ->
        matchesVietnameseQuery(query, summary.course.title, summary.course.code)
    }
}
