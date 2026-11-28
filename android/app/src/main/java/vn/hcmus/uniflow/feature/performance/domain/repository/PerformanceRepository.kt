package vn.hcmus.uniflow.feature.performance.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt

interface PerformanceRepository {
    fun observeCourses(): Flow<List<Course>>
    fun observeCourseAttempts(): Flow<List<CourseAttempt>>
}

