package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

class ValidateFlashcardTest {
    @Test
    fun `rejects flashcard missing front or back`() {
        val missingFront = FlashcardItem(cardId = "c1", front = "   ", back = "Answer")
        val missingBack = FlashcardItem(cardId = "c2", front = "Question", back = "")

        val resFront = validateFlashcardItem(missingFront)
        assertTrue(resFront.isFailure)
        assertEquals(LearningErrorCode.INVALID_ARGUMENT, (resFront.exceptionOrNull() as LearningException).code)

        val resBack = validateFlashcardItem(missingBack)
        assertTrue(resBack.isFailure)
        assertEquals(LearningErrorCode.INVALID_ARGUMENT, (resBack.exceptionOrNull() as LearningException).code)
    }

    @Test
    fun `rejects blank title or empty cards list and accepts valid set`() {
        val validCard = FlashcardItem(cardId = "c1", front = "  UDF  ", back = "  One-way flow  ")
        assertTrue(validateFlashcardSet("  ", listOf(validCard)).isFailure)
        assertTrue(validateFlashcardSet("Set 1", emptyList()).isFailure)

        val ok = validateFlashcardSet("  Set 1  ", listOf(validCard))
        assertTrue(ok.isSuccess)
        assertEquals("Set 1", ok.getOrThrow().first)
        assertEquals("UDF", ok.getOrThrow().second.first().front)
        assertEquals("One-way flow", ok.getOrThrow().second.first().back)
    }
}
