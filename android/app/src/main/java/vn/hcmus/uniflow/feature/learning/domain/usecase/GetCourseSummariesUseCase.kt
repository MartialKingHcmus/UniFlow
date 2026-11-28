package vn.hcmus.uniflow.feature.learning.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import vn.hcmus.uniflow.feature.learning.domain.model.CourseSummary
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.repository.CourseRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository

class GetCourseSummariesUseCase(
    private val courseRepository: CourseRepository,
    private val documentRepository: DocumentRepository,
    private val learningRepository: LearningRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(semesterId: String): Flow<Result<List<CourseSummary>>> {
        if (semesterId.isBlank()) {
            return flowOf(
                Result.failure(
                    LearningException(
                        code = LearningErrorCode.INVALID_ARGUMENT,
                        message = "Mã học kỳ không được để trống.",
                    )
                )
            )
        }

        return courseRepository.observeCoursesBySemester(semesterId).flatMapLatest { coursesResult ->
            val courses = coursesResult.getOrElse { error ->
                return@flatMapLatest flowOf(Result.failure(error))
            }
            if (courses.isEmpty()) {
                return@flatMapLatest flowOf(Result.success(emptyList()))
            }

            val summaryFlows: List<Flow<Result<CourseSummary>>> = courses.map { course ->
                combine(
                    documentRepository.observeReadyDocumentCount(course.courseId),
                    learningRepository.observeNoteCount(course.courseId),
                    learningRepository.observeQuizProgressPercent(course.courseId),
                ) { docCountResult, noteCountResult, quizProgressResult ->
                    val docError = docCountResult.exceptionOrNull()
                        ?: noteCountResult.exceptionOrNull()
                        ?: quizProgressResult.exceptionOrNull()
                    if (docError != null) {
                        Result.failure(docError)
                    } else {
                        Result.success(
                            CourseSummary(
                                course = course,
                                documentCount = docCountResult.getOrThrow(),
                                noteCount = noteCountResult.getOrThrow(),
                                quizProgressPercent = quizProgressResult.getOrThrow(),
                            )
                        )
                    }
                }
            }

            combine(summaryFlows) { results ->
                val firstFailure = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                if (firstFailure != null) {
                    Result.failure(firstFailure)
                } else {
                    Result.success(results.map { it.getOrThrow() })
                }
            }
        }
    }
}
