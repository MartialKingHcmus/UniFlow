package vn.hcmus.uniflow.feature.performance.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal

interface PerformanceRepository {
    fun observeCourses(): Flow<List<Course>>
    fun observeCourseAttempts(): Flow<List<CourseAttempt>>
    fun observeGraduationGoal(): Flow<GraduationGoal>
    suspend fun updateGraduationGoal(goal: GraduationGoal)
    fun observeConductRecords(): Flow<List<ConductRecord>>
    suspend fun saveConductRecord(record: ConductRecord)
}
