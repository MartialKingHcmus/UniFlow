package vn.hcmus.uniflow.feature.performance.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import vn.hcmus.uniflow.feature.performance.domain.model.ConductRecord
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationClassification
import vn.hcmus.uniflow.feature.performance.domain.model.GraduationGoal
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.repository.PerformanceRepository

class FakePerformanceRepository : PerformanceRepository {

    private val coursesFlow = MutableStateFlow(seedCourses())
    private val attemptsFlow = MutableStateFlow(seedAttempts())
    private val goalFlow = MutableStateFlow(
        GraduationGoal(
            classification = GraduationClassification.GOOD,
            targetGpa = GraduationClassification.GOOD.minGpa,
            totalRequiredCredits = 138
        )
    )
    private val conductFlow = MutableStateFlow(seedConductRecords())

    override fun observeCourses(): Flow<List<Course>> = coursesFlow.asStateFlow()

    override fun observeCourseAttempts(): Flow<List<CourseAttempt>> = attemptsFlow.asStateFlow()

    override fun observeGraduationGoal(): Flow<GraduationGoal> = goalFlow.asStateFlow()

    override suspend fun updateGraduationGoal(goal: GraduationGoal) {
        goalFlow.value = goal
    }

    override fun observeConductRecords(): Flow<List<ConductRecord>> = conductFlow.asStateFlow()

    override suspend fun saveConductRecord(record: ConductRecord) {
        conductFlow.update { list ->
            val exists = list.any { it.id == record.id }
            if (exists) list.map { if (it.id == record.id) record else it } else list + record
        }
    }

    companion object {
        val instance: FakePerformanceRepository by lazy { FakePerformanceRepository() }

        private fun seedCourses(): List<Course> = listOf(
            Course("c_nmlt", "CSC10001", "Nhập môn lập trình", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c_vtp1", "MTH10001", "Vi tích phân 1", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.GENERAL),
            Course("c_ktlt", "CSC10002", "Kỹ thuật lập trình", 4, "HK2_2026_2027", 2, true, KnowledgeBlock.FOUNDATION),
            Course("c_ctdl", "CSC10004", "Cấu trúc dữ liệu & Giải thuật", 4, "HK1_2027_2028", 3, true, KnowledgeBlock.FOUNDATION),
            Course("c_mad", "CSC13009", "Phát triển ứng dụng di động", 4, "HK1_2027_2028", 5, false, KnowledgeBlock.ELECTIVE)
        )

        private fun seedAttempts(): List<CourseAttempt> = listOf(
            CourseAttempt("att_1", "u_hoang", "c_nmlt", score10 = 8.5, score4 = 4.0, letterGrade = "A", isPassed = true),
            CourseAttempt("att_2", "u_hoang", "c_vtp1", score10 = 7.2, score4 = 3.0, letterGrade = "B", isPassed = true),
            CourseAttempt("att_3", "u_hoang", "c_ktlt", score10 = 8.0, score4 = 3.5, letterGrade = "B+", isPassed = true)
        )

        private fun seedConductRecords(): List<ConductRecord> = listOf(
            ConductRecord(
                id = "cr_hk1_2026",
                semesterCode = "HK1_2026_2027",
                studyScore = 28,
                communityScore = 25,
                movementScore = 30
            ),
            ConductRecord(
                id = "cr_hk2_2026",
                semesterCode = "HK2_2026_2027",
                studyScore = 30,
                communityScore = 28,
                movementScore = 34
            )
        )
    }
}
