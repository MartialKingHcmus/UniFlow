package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class SyncPendingNotesUseCase(
    private val learningRepository: LearningRepository,
) {
    suspend operator fun invoke(): Result<Int> = learningRepository.syncPending()
}
