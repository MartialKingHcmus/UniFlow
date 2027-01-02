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
}
