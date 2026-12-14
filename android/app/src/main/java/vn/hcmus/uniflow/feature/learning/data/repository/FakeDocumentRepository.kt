package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockDocumentStatus
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository

class FakeDocumentRepository(
    private val behaviorProvider: () -> FakeBehavior = { FakeBehavior() },
    private val uidProvider: () -> String = { MockSession.currentUid },
) : DocumentRepository {

    override fun observeReadyDocumentCount(courseId: String): Flow<Result<Int>> = flow {
        if (courseId.isBlank()) {
            emit(
                Result.failure(
                    LearningException(
                        code = LearningErrorCode.INVALID_ARGUMENT,
                        message = "Mã môn học không hợp lệ.",
                    )
                )
            )
            return@flow
        }
        val uid = uidProvider()
        val behavior = behaviorProvider()
        val accessError = simulateAndValidateAccess(behavior, uid)
        if (accessError != null) {
            emit(Result.failure(accessError))
            return@flow
        }
        val readyCount = MockSeed.documents.count {
            it.ownerUid == uid &&
                it.courseId == courseId &&
                it.status == MockDocumentStatus.READY
        }
        emit(Result.success(readyCount))
    }
}
