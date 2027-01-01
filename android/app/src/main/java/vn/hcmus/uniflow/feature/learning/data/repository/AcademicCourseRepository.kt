package vn.hcmus.uniflow.feature.learning.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import vn.hcmus.uniflow.core.model.CourseRepository as SharedCourseRepository
import vn.hcmus.uniflow.core.model.SemesterRepository
import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.Semester
import vn.hcmus.uniflow.feature.learning.domain.repository.CourseRepository

class AcademicCourseRepository(
    private val ownerUid: String,
    private val courses: SharedCourseRepository,
    private val semesters: SemesterRepository,
) : CourseRepository {
    override fun observeSemesters(): Flow<Result<List<Semester>>> = semesters.observeSemesters(ownerUid)
        .map { refs -> Result.success(refs.map { Semester(it.semesterId, it.label) }) }
        .catch { emit(Result.failure(it)) }

    override fun observeCoursesBySemester(semesterId: String): Flow<Result<List<CourseItem>>> =
        courses.observeCourses(ownerUid)
            .map { refs ->
                Result.success(refs.filter { it.semesterId == semesterId }.map {
                    CourseItem(it.courseId, it.semesterId, it.code ?: it.courseId, it.name)
                })
            }
            .catch { emit(Result.failure(it)) }
}
