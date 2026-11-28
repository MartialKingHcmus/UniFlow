package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.NoteDraft
import vn.hcmus.uniflow.feature.learning.domain.model.NoteLimits

class ValidateNoteTest {

    @Test
    fun `rejects completely empty note and overly long title or content`() {
        val empty = validateNote(NoteDraft("n1", "course_csc13009", null, "   ", "\n  "))
        assertTrue(empty.isFailure)
        assertEquals(LearningErrorCode.INVALID_ARGUMENT, (empty.exceptionOrNull() as LearningException).code)

        val longTitle = validateNote(
            NoteDraft("n1", "course_csc13009", null, "a".repeat(NoteLimits.MAX_TITLE_LENGTH + 1), "ok")
        )
        assertTrue(longTitle.isFailure)

        val longContent = validateNote(
            NoteDraft("n1", "course_csc13009", null, "Ok", "b".repeat(NoteLimits.MAX_CONTENT_LENGTH + 1))
        )
        assertTrue(longContent.isFailure)
    }

    @Test
    fun `derives title automatically when title is blank and content is valid`() {
        val valid = validateNote(
            NoteDraft("n1", "course_csc13009", "doc_001", "", "## Ôn tập Chương 1\nNội dung chi tiết")
        )
        assertTrue(valid.isSuccess)
        assertEquals("Ôn tập Chương 1", valid.getOrThrow().title)
    }
}
