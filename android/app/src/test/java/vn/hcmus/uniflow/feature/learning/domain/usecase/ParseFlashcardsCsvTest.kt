package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParseFlashcardsCsvTest {
    @Test
    fun `parses valid csv with header and quoted commas`() {
        val csv = """
            front,back
            "State, Event",Luồng dữ liệu một chiều
            Coroutines,Lập trình bất đồng bộ trên Kotlin
        """.trimIndent()

        val result = parseFlashcardsCsv(csv)
        assertTrue(result.isSuccess)
        val cards = result.getOrThrow()
        assertEquals(2, cards.size)
        assertEquals("State, Event", cards[0].front)
        assertEquals("Luồng dữ liệu một chiều", cards[0].back)
        assertEquals("Coroutines", cards[1].front)
    }

    @Test
    fun `rejects csv line missing back side`() {
        val csv = """
            Question 1,
        """.trimIndent()
        assertTrue(parseFlashcardsCsv(csv).isFailure)
    }
}
