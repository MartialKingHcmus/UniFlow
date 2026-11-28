package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MakeExcerptTest {

    @Test
    fun `strips Markdown symbols and collapses whitespace`() {
        val md = """
            ## Tiêu đề chính
            - Mục **quan trọng** và *ghi chú* `inline`
            ```kotlin
            val x = 1
            ```
        """.trimIndent()
        val excerpt = makeExcerpt(md, maxChars = 200)
        assertFalse(excerpt.contains("##"))
        assertFalse(excerpt.contains("**"))
        assertFalse(excerpt.contains("```"))
        assertTrue(excerpt.contains("Tiêu đề chính"))
        assertTrue(excerpt.contains("quan trọng"))
    }

    @Test
    fun `truncates with ellipsis when exceeding maxChars`() {
        val excerpt = makeExcerpt("Đây là một đoạn nội dung ghi chú rất dài cho bài kiểm tra", maxChars = 15)
        assertEquals(15, excerpt.length)
        assertTrue(excerpt.endsWith("…"))
    }
}
