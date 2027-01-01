package vn.hcmus.uniflow.feature.performance.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

interface PerformanceRepository {
    val supportsConductPersistence: Boolean get() = true
    fun observeCourses(): Flow<List<Course>>
    suspend fun addCourse(course: Course): Boolean
    suspend fun upsertCoursesReconciled(courses: List<Course>): Map<String, String>
    fun observeCourseAttempts(): Flow<List<CourseAttempt>>
    suspend fun saveAssessments(attemptId: String, assessments: List<AssessmentScore>)
    suspend fun addRetakeAttempt(courseId: String)
    fun observeGraduationGoal(): Flow<GraduationGoal>
    suspend fun updateGraduationGoal(goal: GraduationGoal)
    fun observeConductRecords(): Flow<List<ConductRecord>>
    suspend fun saveConductRecord(record: ConductRecord)
}
