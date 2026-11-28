package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class ComputeSampleSizeTest {

    @Test
    fun `returns 1 when image fits within requested bounds or inputs are invalid`() {
        assertEquals(1, computeSampleSize(640, 420, 1080, 1920))
        assertEquals(1, computeSampleSize(0, 420, 1080, 1920))
    }

    @Test
    fun `returns largest power-of-two sample size covering requested dimensions`() {
        assertEquals(4, computeSampleSize(4000, 3000, 500, 500))
        assertEquals(2, computeSampleSize(2000, 1600, 800, 800))
    }
}
