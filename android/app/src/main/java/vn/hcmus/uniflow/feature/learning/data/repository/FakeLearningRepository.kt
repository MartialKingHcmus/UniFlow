package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class FakeLearningRepository(
    private val behaviorProvider: () -> FakeBehavior = { FakeBehavior() },
    private val uidProvider: () -> String = { MockSession.currentUid },
) : LearningRepository {

    override fun observeNoteCount(courseId: String): Flow<Result<Int>> = flow {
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
        val count = MockSeed.notes.count { it.ownerUid == uid && it.courseId == courseId }
        emit(Result.success(count))
    }

    override fun observeQuizProgressPercent(courseId: String): Flow<Result<Int?>> = flow {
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
        val record = MockSeed.quizProgress.firstOrNull {
            it.ownerUid == uid && it.courseId == courseId
        }
        val percent = if (record == null || record.totalQuestions <= 0) {
            null
        } else {
            ((record.completedQuestions * 100) / record.totalQuestions).coerceIn(0, 100)
        }
        emit(Result.success(percent))
    }
}
