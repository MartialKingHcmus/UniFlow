package vn.hcmus.uniflow.feature.performance

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.repository.FakePerformanceRepository
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseIdPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock

class CourseIdPolicyTest {

    @Test
    fun `canonicalCourseId normalizes whitespace, case and symbols`() {
        assertEquals("c_csc13009", CourseIdPolicy.canonicalCourseId(" csc13009 "))
        assertEquals("c_mth_00003", CourseIdPolicy.canonicalCourseId("MTH 00003"))
        assertEquals("c_csc_10001_a", CourseIdPolicy.canonicalCourseId("csc--10001/a"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `canonicalCourseId rejects blank or symbol-only codes`() {
        CourseIdPolicy.canonicalCourseId("   ---   ")
    }

    @Test
    fun `manual add then import then reimport same code keeps single canonical course`() = runBlocking {
        val repo = FakePerformanceRepository()
        val initialCount = repo.observeCourses().first().size

        val added = repo.addCourse(
            Course(
                id = "c_csc14005_999999999",
                code = "csc14005",
                name = "Xử lý ảnh",
                credits = 4,
                semester = "HK6",
                semesterNumber = 6,
                isRequired = false,
                knowledgeBlock = KnowledgeBlock.SPECIALIZED
            )
        )
        assertTrue(added)

        val firstImport = repo.upsertCoursesReconciled(
            listOf(
                Course(
                    id = "import_tmp_1",
                    code = " CSC14005 ",
                    name = "Xử lý ảnh số (Import v1)",
                    credits = 4,
                    semester = "HK6",
                    semesterNumber = 6,
                    isRequired = true,
                    knowledgeBlock = KnowledgeBlock.SPECIALIZED
                ),
                Course(
                    id = "import_tmp_2",
                    code = "CSC14006",
                    name = "Thị giác máy tính",
                    credits = 4,
                    semester = "HK7",
                    semesterNumber = 7,
                    isRequired = false,
                    knowledgeBlock = KnowledgeBlock.ELECTIVE
                )
            )
        )

        val secondImport = repo.upsertCoursesReconciled(
            listOf(
                Course(
                    id = "reimport_tmp_1",
                    code = "csc14005",
                    name = "Xử lý ảnh số (Reimport v2)",
                    credits = 4,
                    semester = "HK6",
                    semesterNumber = 6,
                    isRequired = true,
                    knowledgeBlock = KnowledgeBlock.SPECIALIZED
                )
            )
        )

        assertEquals("c_csc14005", firstImport["CSC14005"])
        assertEquals("c_csc14006", firstImport["CSC14006"])
        assertEquals("c_csc14005", secondImport["CSC14005"])

        val courses = repo.observeCourses().first()
        assertEquals(initialCount + 2, courses.size)
        assertEquals(1, courses.count { it.code == "CSC14005" })
        assertEquals("c_csc14005", courses.first { it.code == "CSC14005" }.id)
        assertEquals("Xử lý ảnh số (Reimport v2)", courses.first { it.code == "CSC14005" }.name)
    }

    @Test
    fun `reconcileCoursesByCode preserves legacy and timestamped IDs keeping references intact`() {
        val existing = listOf(
            Course("demo-course-1", "CSC10001", "NMLT cũ", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c_csc13009_1710000000", "CSC13009", "MAD cũ", 4, "HK1_2028_2029", 5, true, KnowledgeBlock.SPECIALIZED)
        )
        val existingAttempt = CourseAttempt(
            id = "att_demo",
            userId = "u1",
            courseId = "demo-course-1",
            score10 = 8.0,
            score4 = 3.5,
            letterGrade = "B+",
            isPassed = true,
            status = CourseStatus.PASSED,
            semesterId = "HK1_2026_2027",
            credits = 4
        )

        val incoming = listOf(
            Course("c_csc10001", "csc10001", "Nhập môn lập trình (Mới)", 4, "HK1_2026_2027", 1, true, KnowledgeBlock.FOUNDATION),
            Course("c_csc13009", "CSC13009", "Phát triển ứng dụng di động (Mới)", 4, "HK1_2028_2029", 5, true, KnowledgeBlock.SPECIALIZED),
            Course("arbitrary_id", "CSC14005", "Xử lý ảnh số", 4, "HK2_2028_2029", 6, false, KnowledgeBlock.ELECTIVE)
        )

        val batch = CourseIdPolicy.reconcileCoursesByCode(existing, incoming)
        assertEquals("demo-course-1", batch.codeToCourseId["CSC10001"])
        assertEquals("c_csc13009_1710000000", batch.codeToCourseId["CSC13009"])
        assertEquals("c_csc14005", batch.codeToCourseId["CSC14005"])
        assertEquals(setOf("demo-course-1", "c_csc13009_1710000000"), batch.preservedExistingIds)
        assertEquals(setOf("c_csc14005"), batch.createdIds)
        assertEquals(3, batch.resolvedCourses.size)
        assertTrue(batch.resolvedCourses.any { it.id == existingAttempt.courseId && it.name == "Nhập môn lập trình (Mới)" })
    }
}
