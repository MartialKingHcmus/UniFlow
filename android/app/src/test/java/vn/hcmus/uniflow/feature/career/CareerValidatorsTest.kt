package vn.hcmus.uniflow.feature.career

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.career.domain.usecase.CareerValidators

class CareerValidatorsTest {

    @Test
    fun `isValidIsoDate validates calendar dates and leap years`() {
        assertTrue(CareerValidators.isValidIsoDate("2026-11-29"))
        assertTrue(CareerValidators.isValidIsoDate("2028-02-29"))
        assertFalse(CareerValidators.isValidIsoDate("2026-02-29"))
        assertFalse(CareerValidators.isValidIsoDate("2026-04-31"))
        assertFalse(CareerValidators.isValidIsoDate("2026-13-01"))
        assertFalse(CareerValidators.isValidIsoDate("29-11-2026"))
        assertFalse(CareerValidators.isValidIsoDate(""))
    }

    @Test
    fun `parseIsoDateStartOfDayUtcMs returns epoch for valid date and null otherwise`() {
        assertNotNull(CareerValidators.parseIsoDateStartOfDayUtcMs("2026-11-29"))
        assertNull(CareerValidators.parseIsoDateStartOfDayUtcMs("2026-02-29"))
    }

    @Test
    fun `isValidHttpUrl accepts only http and https with valid host`() {
        assertTrue(CareerValidators.isValidHttpUrl("https://ctsv.hcmus.edu.vn/category/hoc-bong"))
        assertTrue(CareerValidators.isValidHttpUrl("http://example.com/notice"))
        assertFalse(CareerValidators.isValidHttpUrl("ftp://example.com/file"))
        assertFalse(CareerValidators.isValidHttpUrl("javascript:alert(1)"))
        assertFalse(CareerValidators.isValidHttpUrl("not-a-url"))
        assertFalse(CareerValidators.isValidHttpUrl("   "))
    }

    @Test
    fun `canonicalizeUrl normalizes scheme host trailing slash and fragment`() {
        val canonical = CareerValidators.canonicalizeUrl("  HTTPS://CTSV.HCMUS.EDU.VN/hoc-bong/#top  ")
        assertEquals("https://ctsv.hcmus.edu.vn/hoc-bong", canonical)
    }

    @Test
    fun `normalizeSkillKey and parseCommaSeparatedSkills deduplicate case insensitively`() {
        assertEquals("jetpack compose", CareerValidators.normalizeSkillKey("  Jetpack   Compose "))
        val skills = CareerValidators.parseCommaSeparatedSkills("Kotlin, Jetpack Compose, kotlin,  SQL ; ")
        assertEquals(listOf("Kotlin", "Jetpack Compose", "SQL"), skills)
    }
}
