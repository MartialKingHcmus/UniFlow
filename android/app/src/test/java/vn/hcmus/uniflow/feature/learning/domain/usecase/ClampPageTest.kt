package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class ClampPageTest {

    @Test
    fun `returns zero when pageCount is zero or negative`() {
        assertEquals(0, clampPage(3, 0))
        assertEquals(0, clampPage(-2, -1))
    }

    @Test
    fun `clamps page index inside 0 to pageCount - 1`() {
        assertEquals(0, clampPage(-5, 8))
        assertEquals(4, clampPage(4, 8))
        assertEquals(7, clampPage(12, 8))
    }
}
