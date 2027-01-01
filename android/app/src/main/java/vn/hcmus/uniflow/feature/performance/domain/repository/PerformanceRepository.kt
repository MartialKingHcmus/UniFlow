package vn.hcmus.uniflow.feature.performance.domain.repository

import kotlinx.coroutines.flow.Flow
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEntry
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CurriculumVersion
import vn.hcmus.uniflow.feature.performance.domain.model.DegreeAuditReport
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.ReportVersion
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
    fun observeConductEntries(termId: String): Flow<List<ConductEntry>>
    suspend fun saveConductEntry(entry: ConductEntry)
    suspend fun deleteConductEntry(termId: String, entryId: String)

    fun observeScenarios(): Flow<List<GpaScenario>>
    suspend fun saveScenario(scenario: GpaScenario)
    suspend fun deleteScenario(scenarioId: String)
    fun observeGradingPolicy(): Flow<GradingPolicy>
    suspend fun updateGradingPolicy(policy: GradingPolicy)
    fun observeCurriculumVersions(): Flow<List<CurriculumVersion>>
    suspend fun saveCurriculumVersion(version: CurriculumVersion, replaceCourses: Boolean = true)
    fun observeLatestDegreeAudit(): Flow<DegreeAuditReport?>
    suspend fun saveDegreeAuditSnapshot(report: DegreeAuditReport)
    fun observeReportVersions(): Flow<List<ReportVersion>>
    suspend fun saveReportVersion(version: ReportVersion)
}
