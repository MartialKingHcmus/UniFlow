package vn.hcmus.uniflow.feature.performance

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.ui.roadmap.RoadmapViewModel

class RoadmapTest {

    @Test
    fun `addCourse rejects duplicate code and normalizes uppercase`() = runBlocking {
        val repo = FakePerformanceRepository()
        val added = repo.addCourse(
            Course("c_new", "csc14099", "Học máy", 4, "HK6", 6, true, KnowledgeBlock.SPECIALIZED)
        )
        assertTrue(added)
        assertTrue(repo.observeCourses().first().any { it.code == "CSC14099" })

        val duplicate = repo.addCourse(
            Course("c_dup", "CSC10001", "Duplicate", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION)
        )
        assertFalse(duplicate)
    }

    @Test
    fun `resolveStatuses prioritizes passed over failed retake history`() {
        val vm = RoadmapViewModel(FakePerformanceRepository(), Dispatchers.Unconfined)
        val courses = listOf(
            Course("c1", "CSC10001", "NMLT", 4, "HK1", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c2", "CSC10002", "KTLT", 4, "HK2", 2, true, KnowledgeBlock.FOUNDATION),
            Course("c3", "CSC10004", "CTDL", 4, "HK3", 3, true, KnowledgeBlock.FOUNDATION)
        )
        val attempts = listOf(
            CourseAttempt("a1", "u1", "c1", isPassed = false, status = CourseStatus.FAILED),
            CourseAttempt("a2", "u1", "c1", isPassed = true, status = CourseStatus.PASSED),
            CourseAttempt("a3", "u1", "c2", isPassed = false, status = CourseStatus.STUDYING)
        )

        val statuses = vm.resolveStatuses(courses, attempts)
        assertEquals(CourseStatus.PASSED, statuses["c1"])
        assertEquals(CourseStatus.STUDYING, statuses["c2"])
        assertEquals(CourseStatus.PLANNED, statuses["c3"])
        vm.dispose()
    }
}
