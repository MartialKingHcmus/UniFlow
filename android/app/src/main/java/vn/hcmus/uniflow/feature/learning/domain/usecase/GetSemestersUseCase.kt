package vn.hcmus.uniflow.feature.learning.domain.usecase

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.learning.domain.model.Semester
import vn.hcmus.uniflow.feature.learning.domain.repository.CourseRepository

class GetSemestersUseCase(
    private val courseRepository: CourseRepository,
) {
    operator fun invoke(): Flow<Result<List<Semester>>> = courseRepository.observeSemesters()
}
