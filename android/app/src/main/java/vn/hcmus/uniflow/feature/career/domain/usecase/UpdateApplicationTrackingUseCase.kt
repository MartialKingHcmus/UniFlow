package vn.hcmus.uniflow.feature.career.domain.usecase

import vn.hcmus.uniflow.feature.career.domain.model.ApplicationRecord
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStage
import vn.hcmus.uniflow.feature.career.domain.model.ApplicationStatus
import vn.hcmus.uniflow.feature.career.domain.repository.CareerRepository

class UpdateApplicationTrackingUseCase(
    private val repository: CareerRepository
) {
    suspend fun changeStatus(
        record: ApplicationRecord,
        newStatus: ApplicationStatus,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<ApplicationRecord> {
        val updated = applyStatusTransition(record, newStatus, nowEpochMs)
        repository.upsertApplication(updated)
        return Result.success(updated)
    }

    suspend fun changeStage(
        record: ApplicationRecord,
        newStage: ApplicationStage,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Result<ApplicationRecord> {
        val updated = applyStageTransition(record, newStage, nowEpochMs)
        repository.upsertApplication(updated)
        return Result.success(updated)
    }

    fun applyStatusTransition(
        record: ApplicationRecord,
        newStatus: ApplicationStatus,
        nowEpochMs: Long
    ): ApplicationRecord {
        val resolvedStage = when (newStatus) {
            ApplicationStatus.SAVED, ApplicationStatus.PREPARING -> ApplicationStage.NONE
            ApplicationStatus.SUBMITTED -> {
                if (record.stage == ApplicationStage.INTERVIEW) ApplicationStage.INTERVIEW else ApplicationStage.NONE
            }
            ApplicationStatus.CLOSED -> {
                if (record.stage in OUTCOME_STAGES) record.stage else ApplicationStage.NONE
            }
        }
        val submittedAt = when (newStatus) {
            ApplicationStatus.SUBMITTED, ApplicationStatus.CLOSED -> record.submittedAtEpochMs ?: nowEpochMs
            ApplicationStatus.SAVED, ApplicationStatus.PREPARING -> record.submittedAtEpochMs
        }
        return record.copy(
            status = newStatus,
            stage = resolvedStage,
            submittedAtEpochMs = submittedAt
        )
    }

    fun applyStageTransition(
        record: ApplicationRecord,
        newStage: ApplicationStage,
        nowEpochMs: Long
    ): ApplicationRecord {
        val resolvedStatus = when (newStage) {
            ApplicationStage.INTERVIEW -> ApplicationStatus.SUBMITTED
            ApplicationStage.ACCEPTED, ApplicationStage.REJECTED, ApplicationStage.WITHDRAWN -> ApplicationStatus.CLOSED
            ApplicationStage.NONE -> {
                when (record.status) {
                    ApplicationStatus.SAVED, ApplicationStatus.PREPARING, ApplicationStatus.SUBMITTED -> record.status
                    ApplicationStatus.CLOSED -> ApplicationStatus.CLOSED
                }
            }
        }
        val submittedAt = when (resolvedStatus) {
            ApplicationStatus.SUBMITTED, ApplicationStatus.CLOSED -> record.submittedAtEpochMs ?: nowEpochMs
            ApplicationStatus.SAVED, ApplicationStatus.PREPARING -> record.submittedAtEpochMs
        }
        return record.copy(
            status = resolvedStatus,
            stage = newStage,
            submittedAtEpochMs = submittedAt
        )
    }

    companion object {
        private val OUTCOME_STAGES = setOf(
            ApplicationStage.ACCEPTED,
            ApplicationStage.REJECTED,
            ApplicationStage.WITHDRAWN
        )
    }
}
