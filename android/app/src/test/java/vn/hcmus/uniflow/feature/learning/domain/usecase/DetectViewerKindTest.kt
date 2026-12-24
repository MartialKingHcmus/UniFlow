package vn.hcmus.uniflow.feature.learning.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerKind

class DetectViewerKindTest {

    @Test
    fun `prioritizes MIME type over file extension`() {
        assertEquals(ViewerKind.PDF, detectViewerKind("application/pdf", "notes.txt"))
        assertEquals(ViewerKind.IMAGE, detectViewerKind("image/png", "photo.bin"))
        assertEquals(ViewerKind.TEXT, detectViewerKind("text/plain", "readme.unknown"))
    }

    @Test
    fun `falls back to file extension when MIME is blank or generic`() {
        assertEquals(ViewerKind.PDF, detectViewerKind("", "lecture.PDF"))
        assertEquals(ViewerKind.IMAGE, detectViewerKind("application/octet-stream", "scan.jpeg"))
        assertEquals(ViewerKind.IMAGE, detectViewerKind("", "diagram.png"))
        assertEquals(ViewerKind.TEXT, detectViewerKind("", "summary.txt"))
    }

    @Test
    fun `maps office, csv, zip, and unknown types to EXTERNAL`() {
        assertEquals(
            ViewerKind.EXTERNAL,
            detectViewerKind(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "report.docx",
            ),
        )
        assertEquals(ViewerKind.EXTERNAL, detectViewerKind("text/csv", "data.csv"))
        assertEquals(ViewerKind.EXTERNAL, detectViewerKind("application/zip", "bundle.zip"))
        assertEquals(ViewerKind.EXTERNAL, detectViewerKind("", "archive.unknown"))
    }
}
