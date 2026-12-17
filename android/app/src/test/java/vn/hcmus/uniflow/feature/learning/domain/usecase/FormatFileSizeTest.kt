package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatFileSizeTest {

    @Test
    fun `formats zero, bytes, kilobytes, and megabytes`() {
        assertEquals("0 B", formatFileSize(0L))
        assertEquals("0 B", formatFileSize(-10L))
        assertEquals("512 B", formatFileSize(512L))
        assertEquals("1.5 KB", formatFileSize(1536L))
        assertEquals("2.5 MB", formatFileSize(2_621_440L))
    }
}
