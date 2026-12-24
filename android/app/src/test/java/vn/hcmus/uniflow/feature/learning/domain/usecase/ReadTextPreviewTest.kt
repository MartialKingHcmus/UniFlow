package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadTextPreviewTest {

    @Test
    fun `reads full text without truncation when under or equal to maxBytes`() {
        val sample = "Xin chào UniFlow CSC13009!"
        val bytes = sample.toByteArray(StandardCharsets.UTF_8)

        val under = readTextPreview(ByteArrayInputStream(bytes), maxBytes = bytes.size + 10)
        assertEquals(sample, under.content)
        assertFalse(under.truncated)

        val exact = readTextPreview(ByteArrayInputStream(bytes), maxBytes = bytes.size)
        assertEquals(sample, exact.content)
        assertFalse(exact.truncated)
    }

    @Test
    fun `truncates cleanly on UTF-8 boundary when exceeding maxBytes`() {
        val sample = "Tiếng Việt có dấu rất đẹp"
        val bytes = sample.toByteArray(StandardCharsets.UTF_8)
        // Cut right inside a multi-byte Vietnamese character
        val result = readTextPreview(ByteArrayInputStream(bytes), maxBytes = 5)
        assertTrue(result.truncated)
        assertFalse(result.content.contains('\uFFFD'))
        assertTrue(sample.startsWith(result.content))
    }
}
