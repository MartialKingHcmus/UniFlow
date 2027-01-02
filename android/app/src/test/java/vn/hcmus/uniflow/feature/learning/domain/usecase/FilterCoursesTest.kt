package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.CourseItem
import vn.hcmus.uniflow.feature.learning.domain.model.CourseSummary

class FilterCoursesTest {

    private val sampleCourses = listOf(
        CourseSummary(
            course = CourseItem("course_csc13009", "sem_1", "CSC13009", "Phát triển ứng dụng di động"),
            documentCount = 3,
            noteCount = 4,
            quizProgressPercent = 80,
        ),
        CourseSummary(
            course = CourseItem("course_csc13002", "sem_1", "CSC13002", "Nhập môn công nghệ phần mềm"),
            documentCount = 2,
            noteCount = 2,
            quizProgressPercent = 50,
        ),
        CourseSummary(
            course = CourseItem("course_csc14003", "sem_1", "CSC14003", "Cơ sở trí tuệ nhân tạo"),
            documentCount = 1,
            noteCount = 0,
            quizProgressPercent = null,
        ),
        CourseSummary(
            course = CourseItem("course_csc10008", "sem_1", "CSC10008", "Mạng máy tính"),
            documentCount = 0,
            noteCount = 1,
            quizProgressPercent = null,
        ),
    )

    @Test
    fun `blank query returns all courses`() {
        assertEquals(sampleCourses, filterCourses(sampleCourses, ""))
        assertEquals(sampleCourses, filterCourses(sampleCourses, "   "))
    }

    @Test
    fun `matches by Vietnamese title with diacritics`() {
        val result = filterCourses(sampleCourses, "ứng dụng")
        assertEquals(listOf("course_csc13009"), result.map { it.course.courseId })
    }

    @Test
    fun `matches by unaccented Vietnamese query including d stroke`() {
        val mobileResult = filterCourses(sampleCourses, "di dong")
        assertEquals(listOf("course_csc13009"), mobileResult.map { it.course.courseId })

        val aiResult = filterCourses(sampleCourses, "tri tue")
        assertEquals(listOf("course_csc14003"), aiResult.map { it.course.courseId })
    }

    @Test
    fun `matches by course code regardless of case`() {
        val lower = filterCourses(sampleCourses, "csc13002")
        val upper = filterCourses(sampleCourses, "CSC13002")
        assertEquals(listOf("course_csc13002"), lower.map { it.course.courseId })
        assertEquals(listOf("course_csc13002"), upper.map { it.course.courseId })
    }

    @Test
    fun `matches title case-insensitively with uppercase Vietnamese`() {
        val result = filterCourses(sampleCourses, "PHÁT TRIỂN")
        assertEquals(listOf("course_csc13009"), result.map { it.course.courseId })
    }

    @Test
    fun `unmatched query returns empty list`() {
        val result = filterCourses(sampleCourses, "Xác suất thống kê")
        assertTrue(result.isEmpty())
    }
}
