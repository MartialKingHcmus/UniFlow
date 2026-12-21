package vn.hcmus.uniflow.core.firebase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import vn.hcmus.uniflow.core.model.CourseRef
import vn.hcmus.uniflow.core.model.SemesterRef

class FirestoreAcademicReferencesTest {
    @Test fun mapCourseRefHandlesValidAndMalformedFieldsSafely() {
        assertEquals(
            CourseRef(courseId = "c1", semesterId = "s1", name = "Mobile Dev"),
            mapCourseRef("c1", mapOf("semesterId" to " s1 ", "courseName" to " Mobile Dev ")),
        )
        assertNull(mapCourseRef("", mapOf("semesterId" to "s1", "courseName" to "Mobile Dev")))
        assertNull(mapCourseRef("c1", null))
        assertNull(mapCourseRef("c1", mapOf("semesterId" to 123L, "courseName" to "Mobile Dev")))
        assertNull(mapCourseRef("c1", mapOf("semesterId" to "s1", "courseName" to true)))
        assertNull(mapCourseRef("c1", mapOf("semesterId" to "   ", "courseName" to "Mobile Dev")))
        assertNull(mapCourseRef("c1", mapOf("semesterId" to "s1", "courseName" to "\t\n")))
        assertNull(mapCourseRef("c1", mapOf("semesterId" to listOf("s1"), "courseName" to mapOf("vi" to "A"))))
    }

    @Test fun mapSemesterRefHandlesValidAndMalformedFieldsSafely() {
        assertEquals(
            SemesterRef(semesterId = "s1", label = "HK1 2026-2027"),
            mapSemesterRef("s1", mapOf("label" to " HK1 2026-2027 ")),
        )
        assertNull(mapSemesterRef("  ", mapOf("label" to "HK1")))
        assertNull(mapSemesterRef("s1", null))
        assertNull(mapSemesterRef("s1", mapOf("label" to null)))
        assertNull(mapSemesterRef("s1", mapOf("label" to "   ")))
        assertNull(mapSemesterRef("s1", mapOf("label" to 2026)))
        assertNull(mapSemesterRef("s1", mapOf("label" to false)))
        assertNull(mapSemesterRef("s1", mapOf("label" to listOf("HK1"))))
    }
}
