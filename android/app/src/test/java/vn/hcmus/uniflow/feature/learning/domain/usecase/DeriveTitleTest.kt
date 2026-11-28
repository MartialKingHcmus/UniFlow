package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class DeriveTitleTest {

    @Test
    fun `keeps explicit trimmed title when present`() {
        assertEquals("  Tiêu đề riêng  ".trim(), deriveTitle("  Tiêu đề riêng  ", "Nội dung"))
    }

    @Test
    fun `derives title from first meaningful Markdown line when title is blank`() {
        val content = """
            
            ```kotlin
            ## Ghi chú StateFlow **cơ bản**
            Chi tiết bên dưới
        """.trimIndent()
        assertEquals("Ghi chú StateFlow cơ bản", deriveTitle("", content))
        assertEquals("Mục đầu tiên", deriveTitle("   ", "- Mục đầu tiên\n- Mục thứ hai"))
        assertEquals("12345", deriveTitle("", "123456789", maxLength = 5))
    }
}
