package vn.hcmus.uniflow.feature.performance.domain.usecase

import vn.hcmus.uniflow.core.model.AcademicSummary
import vn.hcmus.uniflow.feature.performance.domain.model.ConductComputationResult
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy

/**
 * Derives the cross-feature [AcademicSummary] contract (consumed by TV5 eligibility `23` and TV1 planning)
 * strictly from real [CourseAttempt] and conduct records. Never mixes `GpaScenario` data.
 * Missing GPA remains `null` rather than being coerced to `0.0`.
 */
class ComputeAcademicSummaryUseCase(
    private val gpaUseCase: CalculateGpaUseCase = CalculateGpaUseCase()
) {
    fun compute(
        courses: List<Course>,
        attempts: List<CourseAttempt>,
        policy: GradingPolicy = GradingPolicy(),
        conductComputation: ConductComputationResult? = null
    ): AcademicSummary {
        val effectiveAttempts = gpaUseCase.projectAttemptsWithScale(attempts, policy.scaleTable, courses)
        val gpa = gpaUseCase.calculateNullableCumulativeGpa(courses, effectiveAttempts, policy.retakePolicy)
        val gpaCredits = gpaUseCase.calculateCompletedGpaCreditsAndPoints(courses, effectiveAttempts, policy.retakePolicy).first
        val earnedCredits = gpaUseCase.calculateEarnedCredits(courses, effectiveAttempts, policy.retakePolicy)
        val conductScore = (conductComputation?.officialScore ?: conductComputation?.selfAssessedScore)?.toDouble()

        return AcademicSummary(
            gpa = gpa,
            gpaScale = if (gpa != null) 4.0 else null,
            earnedCredits = earnedCredits,
            gpaCredits = gpaCredits,
            conductScore = conductScore,
            complete = gpa != null && conductComputation?.officialScore != null && policy.verifiedWithUniversity
        )
    }
}
