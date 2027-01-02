package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentLimits
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException

class ValidateUploadTest {

    @Test
    fun `Storage Rules require strictly less than 20 MiB`() {
        val limit = 20L * 1024 * 1024
        assertTrue(validateUpload("a.txt", "text/plain", limit - 1).isSuccess)
        for (bytes in listOf(limit, limit + 1, 25L * 1024 * 1024)) {
            val error = validateUpload("a.txt", "text/plain", bytes).exceptionOrNull()
            assertEquals(DocumentLimits.SIZE_ERROR, error?.message)
        }
    }

    @Test
    fun `rejects empty filename`() {
        val result = validateUpload("   ", "application/pdf", 1024L, "%PDF-1.4".toByteArray())
        assertTrue(result.isFailure)
        assertEquals(LearningErrorCode.INVALID_ARGUMENT, (result.exceptionOrNull() as LearningException).code)
    }

    @Test
    fun `rejects disallowed MIME type`() {
        val result = validateUpload("script.sh", "application/x-sh", 512L)
        assertTrue(result.isFailure)
        assertEquals(LearningErrorCode.INVALID_ARGUMENT, (result.exceptionOrNull() as LearningException).code)
    }

    @Test
    fun `rejects zero and oversized files`() {
        val emptySize = validateUpload("notes.txt", "text/plain", 0L)
        assertTrue(emptySize.isFailure)

        val tooLarge = validateUpload(
            "huge.pdf",
            "application/pdf",
            DocumentLimits.MAX_FILE_SIZE_BYTES + 1L,
            "%PDF-1.7".toByteArray(),
        )
        assertTrue(tooLarge.isFailure)
    }

    @Test
    fun `rejects spoofed PDF and image magic bytes`() {
        val fakePdf = validateUpload("fake.pdf", "application/pdf", 128L, "NOT_PDF".toByteArray())
        assertTrue(fakePdf.isFailure)

        val fakePng = validateUpload("fake.png", "image/png", 128L, byteArrayOf(0x00, 0x01, 0x02, 0x03))
        assertTrue(fakePng.isFailure)

        val fakeJpeg = validateUpload("fake.jpg", "image/jpeg", 128L, byteArrayOf(0x25, 0x50, 0x44))
        assertTrue(fakeJpeg.isFailure)
    }

    @Test
    fun `accepts valid PDF, PNG, JPEG, TXT, and DOCX uploads`() {
        assertTrue(
            validateUpload("lecture.pdf", "application/pdf", 2048L, "%PDF-1.5".toByteArray()).isSuccess
        )
        assertTrue(
            validateUpload(
                "diagram.png",
                "image/png",
                1024L,
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            ).isSuccess
        )
        assertTrue(
            validateUpload(
                "photo.jpg",
                "image/jpeg",
                1024L,
                byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()),
            ).isSuccess
        )
        assertTrue(validateUpload("notes.txt", "text/plain", 256L, "hello".toByteArray()).isSuccess)
        assertTrue(
            validateUpload(
                "report.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                4096L,
            ).isSuccess
        )
    }
}
