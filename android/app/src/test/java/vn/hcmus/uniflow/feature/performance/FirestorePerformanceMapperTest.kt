package vn.hcmus.uniflow.feature.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.performance.data.mapper.FirestorePerformanceMapper
import vn.hcmus.uniflow.feature.performance.domain.model.Course
import vn.hcmus.uniflow.feature.performance.domain.model.CourseAttempt
import vn.hcmus.uniflow.feature.performance.domain.model.CourseStatus
import vn.hcmus.uniflow.feature.performance.domain.model.GpaScenario
import vn.hcmus.uniflow.feature.performance.domain.model.GradingPolicy
import vn.hcmus.uniflow.feature.performance.domain.model.KnowledgeBlock
import vn.hcmus.uniflow.feature.performance.domain.model.RetakePolicy
import vn.hcmus.uniflow.feature.performance.domain.usecase.AssessmentScore

class FirestorePerformanceMapperTest {

    @Test
    fun `courseToMap preserves shared CourseRef keys courseName and semesterId`() {
        val course = Course(
            id = "c_mad",
            code = "csc13009",
            name = "Phát triển ƯD di động",
            credits = 4,
            semester = "HK1_2026_2027",
            semesterNumber = 5,
            isRequired = false,
            knowledgeBlock = KnowledgeBlock.SPECIALIZED,
            prereqCodes = listOf("CSC10002", "CSC10006")
        )
        val raw = FirestorePerformanceMapper.courseToMap(course)

        assertEquals("Phát triển ƯD di động", raw["courseName"])
        assertEquals("HK1_2026_2027", raw["semesterId"])
        assertEquals("CSC13009", raw["code"])

        val roundTrip = FirestorePerformanceMapper.mapCourse("c_mad", raw)
        assertNotNull(roundTrip)
        assertEquals(course.copy(code = "CSC13009"), roundTrip)
    }

    @Test
    fun `attempt round-trip distinguishes null score from zero`() {
        val pending = CourseAttempt(
            id = "att_null",
            userId = "uid1",
            courseId = "c_mad",
            score10 = null,
            score4 = null,
            countsTowardGpa = false,
            countsAsEarned = true,
            status = CourseStatus.STUDYING,
            assessments = listOf(
                AssessmentScore("Quá trình", 40.0, 0.0),
                AssessmentScore("Cuối kỳ", 60.0, null)
            )
        )
        val mapped = FirestorePerformanceMapper.mapAttempt("att_null", "uid1", FirestorePerformanceMapper.attemptToMap(pending))
        assertNotNull(mapped)
        assertNull(mapped!!.score10)
        assertEquals(0.0, mapped.assessments[0].score10!!, 0.001)
        assertNull(mapped.assessments[1].score10)
    }

    @Test
    fun `scenario and grading policy round-trip safely`() {
        val scenario = GpaScenario("sc1", "What-if A", mapOf("c1" to 4.0, "c2" to 3.5), 3.75, 12345L)
        val mappedScenario = FirestorePerformanceMapper.mapScenario("sc1", FirestorePerformanceMapper.scenarioToMap(scenario))
        assertEquals(scenario, mappedScenario)

        val policy = GradingPolicy("default", RetakePolicy.LATEST, verifiedWithUniversity = true)
        val mappedPolicy = FirestorePerformanceMapper.mapPolicy("default", FirestorePerformanceMapper.policyToMap(policy))
        assertTrue(mappedPolicy.verifiedWithUniversity)
        assertEquals(RetakePolicy.LATEST, mappedPolicy.retakePolicy)
    }
}
