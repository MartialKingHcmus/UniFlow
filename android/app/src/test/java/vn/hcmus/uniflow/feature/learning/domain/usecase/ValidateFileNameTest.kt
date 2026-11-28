package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateFileNameTest {

    @Test
    fun `rejects blank, dot segments, forbidden chars, and overly long names`() {
        assertTrue(validateFileName("").isFailure)
        assertTrue(validateFileName("   ").isFailure)
        assertTrue(validateFileName(".").isFailure)
        assertTrue(validateFileName("..").isFailure)
        assertTrue(validateFileName("bad/name.pdf").isFailure)
        assertTrue(validateFileName("bad:name.pdf").isFailure)
        assertTrue(validateFileName("bad*name?.pdf").isFailure)
        assertTrue(validateFileName("a".repeat(121)).isFailure)
    }

    @Test
    fun `trims and accepts valid Vietnamese file names`() {
        val result = validateFileName("  Đề cương Ôn tập 01.pdf  ")
        assertTrue(result.isSuccess)
        assertEquals("Đề cương Ôn tập 01.pdf", result.getOrThrow())
    }
}
