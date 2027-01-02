package vn.hcmus.uniflow.feature.learning.domain.model

data class CourseSummary(
    val course: CourseItem,
    val documentCount: Int,
    val noteCount: Int,
    val quizProgressPercent: Int?,
)
