package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComputePageRenderSizeTest {

    @Test
    fun `preserves aspect ratio when within maxPixels`() {
        val size = computePageRenderSize(pageW = 595, pageH = 842, targetWidthPx = 1080, maxPixels = 4_000_000L)
        assertEquals(1080, size.widthPx)
        assertEquals(1528, size.heightPx)
    }

    @Test
    fun `scales down uniformly so total pixels never exceed maxPixels`() {
        val size = computePageRenderSize(pageW = 600, pageH = 1200, targetWidthPx = 3000, maxPixels = 1_000_000L)
        val totalPixels = size.widthPx.toLong() * size.heightPx.toLong()
        assertTrue(totalPixels <= 1_000_000L)
        assertTrue(size.heightPx > size.widthPx)
    }

    @Test
    fun `guards zero or negative inputs to at least 1px`() {
        val size = computePageRenderSize(pageW = 0, pageH = -5, targetWidthPx = 0, maxPixels = 100L)
        assertTrue(size.widthPx >= 1)
        assertTrue(size.heightPx >= 1)
    }
}
