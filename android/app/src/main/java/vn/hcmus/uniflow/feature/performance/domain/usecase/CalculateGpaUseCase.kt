package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.GradeScaleBand
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class AssessmentScore(
    val name: String,
    val weightPercent: Double,
    val score10: Double?
)

data class TargetCourseScoreResult(
    val currentWeighted: Double?,
    val neededAverage: Double?,
    val remainingWeightPercent: Double,
    val alreadyAchieved: Boolean,
    val isFeasible: Boolean,
    val maxAchievable: Double?
)

/**
 * Pure Kotlin GPA calculator (`16` Phân tích kết quả học tập & mô phỏng GPA).
 * Distinguishes missing scores (`null`) from `0.0`, avoids premature intermediate rounding,
 * separates GPA credits from earned credits, and applies configurable [RetakePolicy].
 */
class CalculateGpaUseCase {

    fun toScore4AndLetter(
        score10: Double,
        scaleTable: List<GradeScaleBand> = GradingPolicy.defaultMoetScaleTable()
    ): Pair<Double, String> {
        val band = resolveScaleBand(score10, scaleTable)
        return band.score4 to band.letter
    }

    fun isPassingScore(
        score10: Double,
        scaleTable: List<GradeScaleBand> = GradingPolicy.defaultMoetScaleTable()
    ): Boolean = resolveScaleBand(score10, scaleTable).isPassing

    /**
     * Re-evaluates attempts that have `score10` under [scaleTable] strictly for in-memory
     * preview without mutating persisted Firestore documents or immutable snapshots.
     * Uses independent [Course.countsInGpa]/[CourseAttempt.gpaEligible] and
     * [Course.countsTowardEarnedCredits]/[CourseAttempt.earnedCreditEligible] flags so
     * `passed -> failed -> passed` transitions never drop exclusions or lock normal failures.
     */
    fun projectAttemptsWithScale(
        attempts: List<CourseAttempt>,
        scaleTable: List<GradeScaleBand> = GradingPolicy.defaultMoetScaleTable(),
        courses: List<Course> = emptyList()
    ): List<CourseAttempt> {
        if (scaleTable.isEmpty()) return attempts
        val courseMap = courses.associateBy { it.id }
        return attempts.map { attempt ->
            val s10 = attempt.score10 ?: return@map attempt
            val course = courseMap[attempt.courseId]
            val effGpaEligible = (course?.countsInGpa ?: true) && attempt.gpaEligible
            val effEarnedEligible = (course?.countsTowardEarnedCredits ?: true) && attempt.earnedCreditEligible
            val (s4, letter) = toScore4AndLetter(s10, scaleTable)
            val passed = isPassingScore(s10, scaleTable)
            attempt.copy(
                score4 = s4,
                letterGrade = letter,
                isPassed = passed,
                countsTowardGpa = effGpaEligible,
                countsAsEarned = effEarnedEligible && passed,
                status = if (passed) CourseStatus.PASSED else CourseStatus.FAILED,
                gpaEligible = effGpaEligible,
                earnedCreditEligible = effEarnedEligible
            )
        }
    }

    private fun resolveScaleBand(
        score10: Double,
        scaleTable: List<GradeScaleBand>
    ): GradeScaleBand {
        val effectiveTable = scaleTable.ifEmpty { GradingPolicy.defaultMoetScaleTable() }
        return effectiveTable.sortedByDescending { it.minScore10 }
            .firstOrNull { score10 >= it.minScore10 }
            ?: effectiveTable.minByOrNull { it.minScore10 }
            ?: GradeScaleBand(0.0, 0.0, "F", isPassing = false)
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

    fun calculatePartialWeightedScore10(assessments: List<AssessmentScore>): Double? {
        val known = assessments.filter { it.score10 != null }
        val knownWeight = known.sumOf { it.weightPercent }
        if (knownWeight <= 0.0) return null
        val weightedSum = known.sumOf { (it.score10 ?: 0.0) * it.weightPercent }
        return round2(weightedSum / knownWeight)
    }

    fun calculateNeededAverageForTarget(
        assessments: List<AssessmentScore>,
        targetScore10: Double,
        maxScale: Double = 10.0
    ): TargetCourseScoreResult {
        if (!hasValidWeights(assessments)) {
            return TargetCourseScoreResult(
                currentWeighted = calculatePartialWeightedScore10(assessments),
                neededAverage = null,
                remainingWeightPercent = 0.0,
                alreadyAchieved = false,
                isFeasible = false,
                maxAchievable = null
            )
        }
        val known = assessments.filter { it.score10 != null }
        val remaining = assessments.filter { it.score10 == null }
        val knownWeight = known.sumOf { it.weightPercent }
        val remainingWeight = remaining.sumOf { it.weightPercent }
        val knownContribution = known.sumOf { (it.score10 ?: 0.0) * (it.weightPercent / 100.0) }
        val currentWeighted = if (knownWeight <= 0.0) null else round2(knownContribution / (knownWeight / 100.0))
        val maxAchievable = round2(knownContribution + maxScale * (remainingWeight / 100.0))

        if (remainingWeight <= 0.0) {
            val achieved = (currentWeighted ?: 0.0) >= targetScore10
            return TargetCourseScoreResult(
                currentWeighted = currentWeighted,
                neededAverage = null,
                remainingWeightPercent = 0.0,
                alreadyAchieved = achieved,
                isFeasible = achieved,
                maxAchievable = currentWeighted
            )
        }

        val rawNeeded = (targetScore10 - knownContribution) / (remainingWeight / 100.0)
        val alreadyAchieved = rawNeeded <= 0.0
        val feasible = rawNeeded <= maxScale
        return TargetCourseScoreResult(
            currentWeighted = currentWeighted,
            neededAverage = round2(max(0.0, rawNeeded)),
            remainingWeightPercent = remainingWeight,
            alreadyAchieved = alreadyAchieved,
            isFeasible = feasible,
            maxAchievable = maxAchievable
        )
    }

    fun applyRetakePolicy(
        attempts: List<CourseAttempt>,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): List<CourseAttempt> {
        return attempts
            .filter { it.countsTowardGpa && (it.score4 != null || it.score10 != null) }
            .groupBy { it.courseId }
            .mapNotNull { (_, list) ->
                when (retakePolicy) {
                    RetakePolicy.BEST -> list.maxWithOrNull(
                        compareBy<CourseAttempt>(
                            { it.score4 ?: -1.0 },
                            { it.score10 ?: -1.0 },
                            { it.attemptNumber }
                        )
                    )
                    RetakePolicy.LATEST -> list.maxByOrNull { it.attemptNumber }
                }
            }
    }

    fun calculateNullableCumulativeGpa(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): Double? {
        val (credits, qualityPoints) = calculateCompletedGpaCreditsAndPoints(courses, attempts, retakePolicy)
        if (credits == 0) return null
        return round2(qualityPoints / credits)
    }

    fun calculateCumulativeGpa(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): Double = calculateNullableCumulativeGpa(courses, attempts, retakePolicy) ?: 0.0

    fun calculateCumulativeGpaScale10(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): Double {
        val courseMap = courses.associateBy { it.id }
        val effectiveAttempts = applyRetakePolicy(attempts, retakePolicy)

        var totalCredits = 0
        var totalPoints = 0.0
        for (attempt in effectiveAttempts) {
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
        semester: String,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): Double {
        val semesterCourses = courses.filter { it.semester == semester }
        return calculateCumulativeGpa(semesterCourses, attempts, retakePolicy)
    }

    fun calculateEarnedCredits(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): Int {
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

        return courses
            .filter { it.id in passedCourseIds }
            .sumOf { it.credits }
    }

    fun calculateCompletedGpaCreditsAndPoints(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): Pair<Int, Double> {
        val courseMap = courses.associateBy { it.id }
        val effectiveAttempts = applyRetakePolicy(attempts, retakePolicy)

        var credits = 0
        var qualityPoints = 0.0
        for (attempt in effectiveAttempts) {
            val course = courseMap[attempt.courseId] ?: continue
            val s4 = attempt.score4 ?: continue
            credits += course.credits
            qualityPoints += course.credits * s4
        }
        return credits to qualityPoints
    }

    /**
     * Simulates a GPA scenario without mutating persisted [realAttempts].
     * Scenario overrides replace (or add) simulated grade4 values per courseId.
     */
    fun simulateScenarioGpa(
        courses: List<Course>,
        realAttempts: List<CourseAttempt>,
        courseScoreOverrides4: Map<String, Double>,
        retakePolicy: RetakePolicy = RetakePolicy.BEST
    ): Double? {
        if (courseScoreOverrides4.isEmpty()) {
            return calculateNullableCumulativeGpa(courses, realAttempts, retakePolicy)
        }
        val simulatedAttempts = realAttempts.toMutableList()
        for ((courseId, overrideScore4) in courseScoreOverrides4) {
            val existingMax = simulatedAttempts.filter { it.courseId == courseId }.maxOfOrNull { it.attemptNumber } ?: 0
            simulatedAttempts += CourseAttempt(
                id = "sim_${courseId}_$existingMax",
                userId = "sim",
                courseId = courseId,
                score4 = overrideScore4.coerceIn(0.0, 4.0),
                isPassed = overrideScore4 >= 1.0,
                countsTowardGpa = true,
                countsAsEarned = overrideScore4 >= 1.0,
                attemptNumber = existingMax + 1,
                status = if (overrideScore4 >= 1.0) CourseStatus.PASSED else CourseStatus.FAILED
            )
        }
        return calculateNullableCumulativeGpa(courses, simulatedAttempts, retakePolicy)
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
