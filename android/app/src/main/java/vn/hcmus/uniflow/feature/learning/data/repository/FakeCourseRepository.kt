package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.Semester
import vn.hcmus.uniflow.feature.learning.domain.repository.CourseRepository

// TODO(TV4): Replace with TV4 CourseRepository implementation when shared contract is ready.
class FakeCourseRepository(
    private val behaviorProvider: () -> FakeBehavior = { FakeBehavior() },
    private val uidProvider: () -> String = { MockSession.currentUid },
) : CourseRepository {

    override fun observeSemesters(): Flow<Result<List<Semester>>> = flow {
        val behavior = behaviorProvider()
        val accessError = simulateAndValidateAccess(behavior, uidProvider())
        if (accessError != null) {
            emit(Result.failure(accessError))
            return@flow
        }
        emit(Result.success(MockSeed.semesters))
    }

    override fun observeCoursesBySemester(semesterId: String): Flow<Result<List<CourseItem>>> = flow {
        if (semesterId.isBlank()) {
            emit(
                Result.failure(
                    LearningException(
                        code = LearningErrorCode.INVALID_ARGUMENT,
                        message = "Mã học kỳ không hợp lệ.",
                    )
                )
            )
            return@flow
        }
        val behavior = behaviorProvider()
        val accessError = simulateAndValidateAccess(behavior, uidProvider())
        if (accessError != null) {
            emit(Result.failure(accessError))
            return@flow
        }
        if (behavior.forceEmpty) {
            emit(Result.success(emptyList()))
            return@flow
        }
        val courses = MockSeed.courses.filter { it.semesterId == semesterId }
        emit(Result.success(courses))
    }
}
