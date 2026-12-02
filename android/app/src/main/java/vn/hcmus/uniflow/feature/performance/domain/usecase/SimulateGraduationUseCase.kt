package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.SimulationResult
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure Kotlin graduation goal simulator (`[P0] Goal Simulator`, Screen 4.3).
 * Computes the required GPA across remaining credits to reach the target classification.
 */
class SimulateGraduationUseCase(
    private val calculateGpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) {

    fun calculateRequiredAverage(
        targetGpa: Double,
        totalGpaCredits: Int,
        currentQualityPoints: Double,
        completedGpaCredits: Int
    ): SimulationResult {
        val currentGpa = if (completedGpaCredits > 0) {
            round2(currentQualityPoints / completedGpaCredits)
        } else {
            0.0
        }
        val remainingCredits = totalGpaCredits - completedGpaCredits
        if (remainingCredits <= 0) {
            return SimulationResult(
                currentGpa = currentGpa,
                completedCredits = completedGpaCredits,
                remainingCredits = 0,
                requiredAverage = 0.0,
                isFeasible = currentGpa >= targetGpa
            )
        }

        val targetTotalPoints = targetGpa * totalGpaCredits
        val pointsNeeded = targetTotalPoints - currentQualityPoints
        val requiredAvg = pointsNeeded / remainingCredits

        return if (requiredAvg > 4.0) {
            SimulationResult(
                currentGpa = currentGpa,
                completedCredits = completedGpaCredits,
                remainingCredits = remainingCredits,
                requiredAverage = round2(requiredAvg),
                isFeasible = false
            )
        } else {
            SimulationResult(
                currentGpa = currentGpa,
                completedCredits = completedGpaCredits,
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
        val (completedCredits, qualityPoints) = calculateGpaUseCase.calculateCompletedGpaCreditsAndPoints(
            courses = courses,
            attempts = attempts
        )
        return calculateRequiredAverage(
            targetGpa = goal.targetGpa,
            totalGpaCredits = goal.totalRequiredCredits,
            currentQualityPoints = qualityPoints,
            completedGpaCredits = completedCredits
        )
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}

