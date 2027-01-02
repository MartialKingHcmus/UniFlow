package vn.hcmus.uniflow.feature.learning.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.Semester

interface CourseRepository {
    fun observeSemesters(): Flow<Result<List<Semester>>>

    fun observeCoursesBySemester(semesterId: String): Flow<Result<List<CourseItem>>>
}
