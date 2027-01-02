package vn.hcmus.uniflow.feature.learning.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteSourceStatusTest {
    @Test fun `ready source distinguishes current and newer versions numerically`() {
        assertEquals(NoteSourceStatus.CURRENT, resolveNoteSourceStatus("v1", "READY", "v1"))
        assertEquals(NoteSourceStatus.NEWER_VERSION, resolveNoteSourceStatus("v9", "READY", "v10"))
        assertEquals(NoteSourceStatus.UNKNOWN, resolveNoteSourceStatus("v2", "READY", "v1"))
    }

    @Test fun `confirmed deletion or pending deletion is distinct from unknown source`() {
        assertEquals(NoteSourceStatus.DELETED, resolveNoteSourceStatus("v1", "DELETED", null))
        assertEquals(NoteSourceStatus.DELETING, resolveNoteSourceStatus("v1", "DELETING", "v1"))
        assertEquals(NoteSourceStatus.UNKNOWN, resolveNoteSourceStatus("v1", null, null))
        assertEquals(NoteSourceStatus.UNKNOWN, resolveNoteSourceStatus("v1", "PENDING", "v1"))
        assertEquals(NoteSourceStatus.UNKNOWN, resolveNoteSourceStatus("v1", "READY", null))
        assertEquals(NoteSourceStatus.UNKNOWN, resolveNoteSourceStatus("v1", "READY", "v0"))
    }

    @Test fun `draft validation uses current Firestore field limits and trims input`() {
        val normalized = SourceNoteDraft("  Title ", " Body  ", " Topic ", NoteUnderstanding.REVIEW_NEEDED).validated()
        assertEquals(SourceNoteDraft("Title", "Body", "Topic", NoteUnderstanding.REVIEW_NEEDED), normalized)
        org.junit.Assert.assertTrue(runCatching { SourceNoteDraft("", "body").validated() }.isFailure)
        org.junit.Assert.assertTrue(runCatching { SourceNoteDraft("title", "   ").validated() }.isFailure)
        org.junit.Assert.assertTrue(runCatching { SourceNoteDraft("t", "b", "x".repeat(121)).validated() }.isFailure)
        org.junit.Assert.assertTrue(runCatching { SourceNoteDraft("x".repeat(121), "b").validated() }.isFailure)
        org.junit.Assert.assertTrue(runCatching { SourceNoteDraft("t", "x".repeat(20_001)).validated() }.isFailure)
    }

    @Test fun `clarification queue prioritizes unresolved then review-needed newest first`() {
        fun note(id: String, understanding: NoteUnderstanding, updated: Long, topic: String) = SourceNote(
            id, id, "body", NoteSource("doc", "v1", 2),
            topic = topic, understanding = understanding, updatedAtMillis = updated,
        )
        val notes = listOf(
            note("clarified", NoteUnderstanding.CLARIFIED, 99, "Graph"),
            note("review", NoteUnderstanding.REVIEW_NEEDED, 88, "Tree"),
            note("older", NoteUnderstanding.UNRESOLVED, 1, "Graph"),
            note("newer", NoteUnderstanding.UNRESOLVED, 2, "Graph"),
            note("untagged", NoteUnderstanding.REVIEW_NEEDED, 3, ""),
        )
        assertEquals(listOf("newer", "older", "review", "untagged"),
            visibleSourceNotes(notes, true, null).map { it.id })
        assertEquals(listOf("clarified", "review", "untagged", "newer", "older"),
            visibleSourceNotes(notes, false, null).map { it.id })
        assertEquals(listOf("newer", "older"), visibleSourceNotes(notes, true, "Graph").map { it.id })
        assertEquals(listOf("untagged"), visibleSourceNotes(notes, false, "").map { it.id })
    }
}
