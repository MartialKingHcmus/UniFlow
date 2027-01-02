package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.BlockProgress
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationProgressSummary
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock

/**
 * Pure Kotlin graduation progress aggregator (`F4.15` Graduation Progress Tracker `[P0]`).
 */
class CalculateProgressUseCase(
    private val calculateGpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) {

    fun summarize(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        totalRequiredCredits: Int = 138
    ): GraduationProgressSummary {
        val passedCourseIds = attempts
            .filter { it.isPassed || it.status == CourseStatus.PASSED }
            .map { it.courseId }
            .toSet()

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
        val gpa = calculateGpaUseCase.calculateCumulativeGpa(courses, attempts)

        return GraduationProgressSummary(
            earnedCredits = earnedCredits,
            totalRequiredCredits = totalRequiredCredits,
            cumulativeGpa = gpa,
            blockProgress = blockProgress,
            remainingRequiredCourses = remainingRequired
        )
    }
}
