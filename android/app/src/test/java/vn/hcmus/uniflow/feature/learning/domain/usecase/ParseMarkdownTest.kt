package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.InlineSpan
import vn.hcmus.uniflow.feature.learning.domain.model.MarkdownBlock

class ParseMarkdownTest {

    @Test
    fun `parses headings, bullets, ordered lists, code blocks, and Vietnamese paragraphs`() {
        val md = """
            # Chương 1
            ## Mục nhỏ
            ### Chi tiết
            Đoạn văn có **in đậm**, *in nghiêng*, và `StateFlow`.

            - Ý đầu tiên
            * Ý thứ hai
            1. Bước một
            2. Bước hai

            ```kotlin
            val a = 1
            ```
        """.trimIndent()

        val blocks = parseMarkdown(md)
        assertTrue(blocks[0] is MarkdownBlock.Heading && (blocks[0] as MarkdownBlock.Heading).level == 1)
        assertTrue(blocks[1] is MarkdownBlock.Heading && (blocks[1] as MarkdownBlock.Heading).level == 2)
        assertTrue(blocks[2] is MarkdownBlock.Heading && (blocks[2] as MarkdownBlock.Heading).level == 3)

        val para = blocks[3] as MarkdownBlock.Paragraph
        assertTrue(para.spans.any { it is InlineSpan.Bold && it.text == "in đậm" })
        assertTrue(para.spans.any { it is InlineSpan.Italic && it.text == "in nghiêng" })
        assertTrue(para.spans.any { it is InlineSpan.InlineCode && it.text == "StateFlow" })

        assertTrue(blocks[4] is MarkdownBlock.BulletItem)
        assertTrue(blocks[5] is MarkdownBlock.BulletItem)
        assertEquals(1, (blocks[6] as MarkdownBlock.OrderedItem).number)
        assertEquals(2, (blocks[7] as MarkdownBlock.OrderedItem).number)

        val code = blocks[8] as MarkdownBlock.CodeBlock
        assertEquals("kotlin", code.language)
        assertEquals("val a = 1", code.code)
    }

    @Test
    fun `renders malformed or unsupported syntax literally without throwing`() {
        val weird = "Văn bản **chưa đóng, [link](url), > trích dẫn, ```chưa đóng\ndòng code"
        val blocks = parseMarkdown(weird)
        assertTrue(blocks.isNotEmpty())
    }
}
