package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.SimulationResult
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure Kotlin graduation goal simulator (`[P0] Goal Simulator`, Screen 4.3).
 * Uses [gpaCredits] for current GPA calculation and [earnedCredits] (passed courses only)
 * for remaining graduation credits.
 */
class SimulateGraduationUseCase(
    private val calculateGpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) {

    fun calculateRequiredAverage(
        targetGpa: Double,
        totalRequiredCredits: Int,
        currentQualityPoints: Double,
        gpaCredits: Int,
        earnedCredits: Int = gpaCredits
    ): SimulationResult {
        val currentGpa = if (gpaCredits > 0) {
            round2(currentQualityPoints / gpaCredits)
        } else {
            0.0
        }
        val remainingCredits = totalRequiredCredits - earnedCredits
        if (remainingCredits <= 0) {
            return SimulationResult(
                currentGpa = currentGpa,
                gpaCredits = gpaCredits,
                earnedCredits = earnedCredits,
                remainingCredits = 0,
                requiredAverage = 0.0,
                isFeasible = currentGpa >= targetGpa
            )
        }

        val targetTotalPoints = targetGpa * totalRequiredCredits
        val pointsNeeded = targetTotalPoints - currentQualityPoints
        val requiredAvg = pointsNeeded / remainingCredits

        return if (requiredAvg > 4.0) {
            SimulationResult(
                currentGpa = currentGpa,
                gpaCredits = gpaCredits,
                earnedCredits = earnedCredits,
                remainingCredits = remainingCredits,
                requiredAverage = round2(requiredAvg),
                isFeasible = false
            )
        } else {
            SimulationResult(
                currentGpa = currentGpa,
                gpaCredits = gpaCredits,
                earnedCredits = earnedCredits,
                remainingCredits = remainingCredits,
                requiredAverage = round2(max(0.0, requiredAvg)),
                isFeasible = true
            )
        }
    }

    fun simulateForCourses(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        goal: GraduationGoal
    ): SimulationResult {
        val (gpaCredits, qualityPoints) = calculateGpaUseCase.calculateCompletedGpaCreditsAndPoints(
            courses = courses,
            attempts = attempts
        )
        val earnedCredits = calculateGpaUseCase.calculateEarnedCredits(
            courses = courses,
            attempts = attempts
        )
        return calculateRequiredAverage(
            targetGpa = goal.targetGpa,
            totalRequiredCredits = goal.totalRequiredCredits,
            currentQualityPoints = qualityPoints,
            gpaCredits = gpaCredits,
            earnedCredits = earnedCredits
        )
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
