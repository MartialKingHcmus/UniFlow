package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.MarkdownFormat
import vn.hcmus.uniflow.feature.learning.domain.model.TextSelectionRange

class ApplyMarkdownFormatTest {

    @Test
    fun `inserts bold markers at cursor when nothing is selected`() {
        val result = applyMarkdownFormat("Xin chào", TextSelectionRange(4, 4), MarkdownFormat.BOLD)
        assertEquals("Xin ****chào", result.text)
        assertEquals(TextSelectionRange(6, 6), result.selection)
    }

    @Test
    fun `wraps selected text in bold and code block`() {
        val bold = applyMarkdownFormat("Học Compose", TextSelectionRange(4, 11), MarkdownFormat.BOLD)
        assertEquals("Học **Compose**", bold.text)
        assertEquals(TextSelectionRange(6, 13), bold.selection)

        val code = applyMarkdownFormat("val x = 1", TextSelectionRange(0, 9), MarkdownFormat.CODE_BLOCK)
        assertEquals("```\nval x = 1\n```", code.text)
        assertEquals(TextSelectionRange(4, 13), code.selection)
    }

    @Test
    fun `prepends bullet and heading prefix at current line start`() {
        val bullet = applyMarkdownFormat("Dòng 1\nDòng 2", TextSelectionRange(9, 9), MarkdownFormat.BULLET_LIST)
        assertEquals("Dòng 1\n- Dòng 2", bullet.text)
        assertEquals(TextSelectionRange(11, 11), bullet.selection)

        val heading = applyMarkdownFormat("Mở đầu", TextSelectionRange(2, 2), MarkdownFormat.HEADING)
        assertEquals("## Mở đầu", heading.text)
        assertEquals(TextSelectionRange(5, 5), heading.selection)
    }
}
