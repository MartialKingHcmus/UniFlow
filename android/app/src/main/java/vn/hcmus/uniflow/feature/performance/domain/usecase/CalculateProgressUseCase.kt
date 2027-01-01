package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.BlockProgress
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationProgressSummary
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy

/**
 * Pure Kotlin graduation progress aggregator (`F4.15` Graduation Progress Tracker `[P0]`).
 */
class CalculateProgressUseCase(
    private val calculateGpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) {

    fun summarize(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        totalRequiredCredits: Int = 138,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): GraduationProgressSummary {
        val attemptsByCourse = attempts.groupBy { it.courseId }
        val passedCourseIds = courses.filter { course ->
            val list = attemptsByCourse[course.id].orEmpty()
            if (list.isEmpty()) return@filter false
            when (retakePolicy) {
                RetakePolicy.BEST -> list.any { (it.isPassed || it.status == CourseStatus.PASSED) && it.countsAsEarned }
                RetakePolicy.LATEST -> {
                    val latest = list.maxByOrNull { it.attemptNumber } ?: return@filter false
                    (latest.isPassed || latest.status == CourseStatus.PASSED) && latest.countsAsEarned
                }
            }
        }.map { it.id }.toSet()

        val earnedCredits = courses
            .filter { it.id in passedCourseIds }
            .sumOf { it.credits }

        val blockProgress = KnowledgeBlock.entries.map { block ->
            val blockCourses = courses.filter { it.knowledgeBlock == block }
            val required = blockCourses.sumOf { it.credits }
            val earned = blockCourses.filter { it.id in passedCourseIds }.sumOf { it.credits }
            BlockProgress(
                block = block,
                earnedCredits = earned,
                requiredCredits = required
            )
        }.filter { it.requiredCredits > 0 }

        val remainingRequired = courses.filter { it.isRequired && it.id !in passedCourseIds }
        val gpa = calculateGpaUseCase.calculateCumulativeGpa(courses, attempts, retakePolicy)

        return GraduationProgressSummary(
            earnedCredits = earnedCredits,
            totalRequiredCredits = totalRequiredCredits,
            cumulativeGpa = gpa,
            blockProgress = blockProgress,
            remainingRequiredCourses = remainingRequired
        )
    }
}
