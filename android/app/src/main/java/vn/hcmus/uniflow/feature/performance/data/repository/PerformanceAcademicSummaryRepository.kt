package vn.hcmus.uniflow.feature.performance.data.repository

import kotlinx.coroutines.flow.first
import vn.hcmus.uniflow.core.model.AcademicSummary
import vn.hcmus.uniflow.core.model.AcademicSummaryRepository
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.usecase.ComputeAcademicSummaryUseCase
import vn.hcmus.uniflow.feature.performance.domain.usecase.ComputeConductScoreUseCase

/**
 * TV4 implementation of the shared [AcademicSummaryRepository] contract.
 * Enforces owner isolation by returning `null` for blank or mismatched UIDs.
 */
class PerformanceAcademicSummaryRepository(
    private val ownerUid: String,
    private val performanceRepository: PerformanceRepository,
    private val computeSummary: ComputeAcademicSummaryUseCase = ComputeAcademicSummaryUseCase(),
    private val computeConduct: ComputeConductScoreUseCase = ComputeConductScoreUseCase()
) : AcademicSummaryRepository {

    override suspend fun getForOwner(uid: String): AcademicSummary? {
        if (uid.isBlank() || uid != ownerUid) return null

        val courses = performanceRepository.observeCourses().first()
        val attempts = performanceRepository.observeCourseAttempts().first()
        val policy = performanceRepository.observeGradingPolicy().first()
        val conductRecords = performanceRepository.observeConductRecords().first()

        val latestTermId = conductRecords
            .maxByOrNull { it.semesterCode }
            ?.semesterCode
        val conductComputation = latestTermId?.let { termId ->
            val entries = performanceRepository.observeConductEntries(termId).first()
            if (entries.isEmpty()) null else computeConduct.compute(termId, entries)
        }

        return computeSummary.compute(
            courses = courses,
            attempts = attempts,
            policy = policy,
            conductComputation = conductComputation
        )
    }
}
