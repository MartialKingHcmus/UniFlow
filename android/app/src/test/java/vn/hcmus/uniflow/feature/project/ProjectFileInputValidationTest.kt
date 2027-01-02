package vn.hcmus.uniflow.feature.project

import org.junit.Assert.*
import org.junit.Test
import vn.hcmus.uniflow.core.model.MAX_PROJECT_FILE_BYTES
import vn.hcmus.uniflow.feature.project.domain.*

class ProjectFileInputValidationTest {
    @Test fun reportedAclPdfAndFiveMiBAreAccepted() {
        assertEquals("application/pdf", ProjectFileInputValidation.mimeType("2026.findings-acl.1147.pdf"))
        ProjectFileInputValidation.size(5L * 1024 * 1024)
        assertEquals("application/pdf", ProjectFileInputValidation.mimeType("Đề bài (bản 1).PDF"))
    }
    @Test fun emptyAndOversizedFilesHaveDifferentProblems() {
        assertEquals(ProjectFileInputIssue.EMPTY, problem { ProjectFileInputValidation.size(0) })
        assertEquals(ProjectFileInputIssue.TOO_LARGE, problem { ProjectFileInputValidation.size(MAX_PROJECT_FILE_BYTES) })
        ProjectFileInputValidation.size(MAX_PROJECT_FILE_BYTES - 1)
        ProjectFileInputValidation.size(0, complete = false)
    }
    @Test fun unsupportedTypeIsDistinctFromUnsafeName() {
        assertEquals(ProjectFileInputIssue.TYPE, problem { ProjectFileInputValidation.mimeType("example.exe") })
        assertEquals(ProjectFileInputIssue.NAME, problem { ProjectFileInputValidation.mimeType("../example.pdf") })
        assertEquals(ProjectFileInputIssue.NAME, problem { ProjectFileInputValidation.mimeType(" example.pdf") })
    }
    private fun problem(block: () -> Unit): ProjectFileInputIssue {
        try { block(); throw AssertionError("Expected invalid file input") }
        catch (error: ProjectFileInputException) { return error.issue }
    }
}
