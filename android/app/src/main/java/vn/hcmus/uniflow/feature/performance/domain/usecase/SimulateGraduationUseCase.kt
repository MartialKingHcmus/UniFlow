package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.model.SimulationResult
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure Kotlin graduation goal simulator (`16` Goal Simulator, Screen 4.3).
 * Uses [gpaCredits] for current GPA and [earnedCredits] (passed courses only)
 * for remaining graduation credits, with `0/0` guards on [maxPossibleGpa] and [alreadyAchieved].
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
        val nullableCurrentGpa = if (gpaCredits > 0) {
            round2(currentQualityPoints / gpaCredits)
        } else {
            null
        }
        val currentGpa = nullableCurrentGpa ?: 0.0
        val remainingCredits = max(0, totalRequiredCredits - earnedCredits)
        val maxDen = gpaCredits + remainingCredits
        val maxPossibleGpa = if (maxDen <= 0) {
            null
        } else {
            round2((currentQualityPoints + remainingCredits * 4.0) / maxDen)
        }

        if (remainingCredits <= 0) {
            val achieved = nullableCurrentGpa != null && nullableCurrentGpa >= targetGpa
            return SimulationResult(
                currentGpa = currentGpa,
                gpaCredits = gpaCredits,
                earnedCredits = earnedCredits,
                remainingCredits = 0,
                requiredAverage = 0.0,
                isFeasible = achieved,
                nullableCurrentGpa = nullableCurrentGpa,
                alreadyAchieved = achieved,
                maxPossibleGpa = maxPossibleGpa
            )
        }

        val targetTotalPoints = targetGpa * totalRequiredCredits
        val pointsNeeded = targetTotalPoints - currentQualityPoints
        val requiredAvg = pointsNeeded / remainingCredits
        val alreadyAchieved = requiredAvg <= 0.0

        return if (requiredAvg > 4.0) {
            SimulationResult(
                currentGpa = currentGpa,
                gpaCredits = gpaCredits,
                earnedCredits = earnedCredits,
                remainingCredits = remainingCredits,
                requiredAverage = round2(requiredAvg),
                isFeasible = false,
                nullableCurrentGpa = nullableCurrentGpa,
                alreadyAchieved = false,
                maxPossibleGpa = maxPossibleGpa
            )
        } else {
            SimulationResult(
                currentGpa = currentGpa,
                gpaCredits = gpaCredits,
                earnedCredits = earnedCredits,
                remainingCredits = remainingCredits,
                requiredAverage = round2(max(0.0, requiredAvg)),
                isFeasible = true,
                nullableCurrentGpa = nullableCurrentGpa,
                alreadyAchieved = alreadyAchieved,
                maxPossibleGpa = maxPossibleGpa
            )
        }
    }

    fun simulateForCourses(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        goal: GraduationGoal,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): SimulationResult {
        val (gpaCredits, qualityPoints) = calculateGpaUseCase.calculateCompletedGpaCreditsAndPoints(
            courses = courses,
            attempts = attempts,
            retakePolicy = retakePolicy
        )
        val earnedCredits = calculateGpaUseCase.calculateEarnedCredits(
            courses = courses,
            attempts = attempts,
            retakePolicy = retakePolicy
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
