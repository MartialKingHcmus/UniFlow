package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import kotlin.math.abs
import kotlin.math.roundToInt

data class AssessmentScore(
    val name: String,
    val weightPercent: Double,
    val score10: Double?
)

/**
 * Pure Kotlin GPA calculator (`[P0] GPA Calculator`).
 * Distinguishes GPA credits (all GPA-counted attempts including failed) from earned credits
 * (passed courses only), deduplicating retakes and improvements.
 */
class CalculateGpaUseCase {

    fun toScore4AndLetter(score10: Double): Pair<Double, String> = when {
        score10 >= 8.5 -> 4.0 to "A"
        score10 >= 8.0 -> 3.5 to "B+"
        score10 >= 7.0 -> 3.0 to "B"
        score10 >= 6.5 -> 2.5 to "C+"
        score10 >= 5.5 -> 2.0 to "C"
        score10 >= 5.0 -> 1.5 to "D+"
        score10 >= 4.0 -> 1.0 to "D"
        else -> 0.0 to "F"
    }

    fun hasValidWeights(assessments: List<AssessmentScore>): Boolean {
        if (assessments.isEmpty()) return false
        val totalWeight = assessments.sumOf { it.weightPercent }
        return abs(totalWeight - 100.0) < 0.01
    }

    fun calculateWeightedScore10(assessments: List<AssessmentScore>): Double? {
        if (!hasValidWeights(assessments)) return null
        if (assessments.any { it.score10 == null }) return null
        val total = assessments.sumOf { (it.score10 ?: 0.0) * (it.weightPercent / 100.0) }
        return round2(total)
    }

    fun calculateCumulativeGpa(
        courses: List<Course>,
        attempts: List<CourseAttempt>
    ): Double {
        val (credits, qualityPoints) = calculateCompletedGpaCreditsAndPoints(courses, attempts)
        if (credits == 0) return 0.0
        return round2(qualityPoints / credits)
    }

    fun calculateCumulativeGpaScale10(
        courses: List<Course>,
        attempts: List<CourseAttempt>
    ): Double {
        val courseMap = courses.associateBy { it.id }
        val bestAttempts = attempts
            .filter { it.countsTowardGpa && it.score10 != null }
            .groupBy { it.courseId }
            .mapNotNull { (_, list) -> list.maxByOrNull { it.score10 ?: -1.0 } }

        var totalCredits = 0
        var totalPoints = 0.0
        for (attempt in bestAttempts) {
            val course = courseMap[attempt.courseId] ?: continue
            val s10 = attempt.score10 ?: continue
            totalCredits += course.credits
            totalPoints += course.credits * s10
        }
        if (totalCredits == 0) return 0.0
        return round2(totalPoints / totalCredits)
    }

    fun calculateSemesterGpa(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        semester: String
    ): Double {
        val semesterCourses = courses.filter { it.semester == semester }
        return calculateCumulativeGpa(semesterCourses, attempts)
    }

    fun calculateEarnedCredits(
        courses: List<Course>,
        attempts: List<CourseAttempt>
    ): Int {
        val passedCourseIds = attempts
            .filter { it.isPassed || it.status == CourseStatus.PASSED }
            .map { it.courseId }
            .toSet()

        return courses
            .filter { it.id in passedCourseIds }
            .sumOf { it.credits }
    }

    fun calculateCompletedGpaCreditsAndPoints(
        courses: List<Course>,
        attempts: List<CourseAttempt>
    ): Pair<Int, Double> {
        val courseMap = courses.associateBy { it.id }
        val bestAttempts = attempts
            .filter { it.countsTowardGpa && it.score4 != null }
            .groupBy { it.courseId }
            .mapNotNull { (_, list) -> list.maxByOrNull { it.score4 ?: -1.0 } }

        var credits = 0
        var qualityPoints = 0.0
        for (attempt in bestAttempts) {
            val course = courseMap[attempt.courseId] ?: continue
            val s4 = attempt.score4 ?: continue
            credits += course.credits
            qualityPoints += course.credits * s4
        }
        return credits to round2(qualityPoints)
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
