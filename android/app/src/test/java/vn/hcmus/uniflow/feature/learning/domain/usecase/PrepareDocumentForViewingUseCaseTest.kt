package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerContent
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerException
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason

class PrepareDocumentForViewingUseCaseTest {

    private lateinit var tempCacheDir: File
    private var behavior = FakeBehavior(delayMs = 0L)

    @Before
    fun setUp() {
        tempCacheDir = File(System.getProperty("java.io.tmpdir"), "uniflow_prepare_test_${System.nanoTime()}")
        tempCacheDir.mkdirs()
        behavior = FakeBehavior(delayMs = 0L)
        MockSession.reset()
    }

    @After
    fun tearDown() {
        MockSession.reset()
        tempCacheDir.deleteRecursively()
    }

    private fun createUseCase(
        docs: List<DocumentItem>,
        pdfPageCountProvider: suspend (File) -> Result<Int> = { Result.success(8) },
    ): PrepareDocumentForViewingUseCase {
        val docRepo = FakeDocumentRepository(
            behaviorProvider = { behavior },
            initialDocuments = docs,
        )
        val fileRepo = FakeLearningFileRepository(
            cacheRootProvider = { tempCacheDir },
            uidProvider = { MockSession.currentUid },
            assetStreamProvider = { path ->
                when {
                    path.endsWith(".pdf") -> ByteArrayInputStream("%PDF-1.4 sample".toByteArray())
                    path.endsWith(".png") -> ByteArrayInputStream(byteArrayOf(1, 2, 3, 4))
                    path.endsWith(".txt") -> ByteArrayInputStream("Xin chào tiếng Việt".toByteArray())
                    else -> ByteArrayInputStream("PK_OFFICE".toByteArray())
                }
            },
            failOpenProvider = { behavior.failOpen },
            missingFileProvider = { behavior.missingFile },
            corruptPdfProvider = { behavior.corruptPdf },
        )
        return PrepareDocumentForViewingUseCase(
            documentRepository = docRepo,
            fileRepository = fileRepo,
            pdfPageCountProvider = pdfPageCountProvider,
        )
    }

    @Test
    fun `missing document returns NOT_FOUND`() = runBlocking {
        val useCase = createUseCase(emptyList())
        val result = useCase("doc_unknown")
        assertTrue(result.isFailure)
        assertEquals(ViewerFailureReason.NOT_FOUND, (result.exceptionOrNull() as ViewerException).reason)
    }

    @Test
    fun `other user document returns PERMISSION_DENIED`() = runBlocking {
        val useCase = createUseCase(listOf(sampleDoc("doc_1", MockSession.DEFAULT_UID, "a.pdf", "application/pdf", DocumentStatus.READY)))
        MockSession.currentUid = MockSession.OTHER_UID

        val result = useCase("doc_1")
        assertTrue(result.isFailure)
        assertEquals(ViewerFailureReason.PERMISSION_DENIED, (result.exceptionOrNull() as ViewerException).reason)
    }

    @Test
    fun `non-READY document returns NOT_READY`() = runBlocking {
        val useCase = createUseCase(listOf(sampleDoc("doc_p", MockSession.DEFAULT_UID, "a.pdf", "application/pdf", DocumentStatus.PENDING)))
        val result = useCase("doc_p")
        assertTrue(result.isFailure)
        assertEquals(ViewerFailureReason.NOT_READY, (result.exceptionOrNull() as ViewerException).reason)
    }

    @Test
    fun `READY documents map to matching ViewerContent by type`() = runBlocking {
        val useCase = createUseCase(
            listOf(
                sampleDoc("doc_pdf", MockSession.DEFAULT_UID, "lec.pdf", "application/pdf", DocumentStatus.READY),
                sampleDoc("doc_img", MockSession.DEFAULT_UID, "diag.png", "image/png", DocumentStatus.READY),
                sampleDoc("doc_txt", MockSession.DEFAULT_UID, "note.txt", "text/plain", DocumentStatus.READY),
                sampleDoc("doc_ext", MockSession.DEFAULT_UID, "rep.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", DocumentStatus.READY),
            )
        )

        val pdf = useCase("doc_pdf").getOrThrow().content as ViewerContent.Pdf
        assertEquals(8, pdf.pageCount)

        val img = useCase("doc_img").getOrThrow().content
        assertTrue(img is ViewerContent.Image)

        val txt = useCase("doc_txt").getOrThrow().content as ViewerContent.Text
        assertEquals("Xin chào tiếng Việt", txt.content)

        val ext = useCase("doc_ext").getOrThrow().content as ViewerContent.External
        assertEquals("rep.docx", ext.fileName)
    }

    private fun sampleDoc(
        id: String,
        ownerUid: String,
        name: String,
        mime: String,
        status: DocumentStatus,
    ): DocumentItem = DocumentItem(
        documentId = id,
        ownerUid = ownerUid,
        courseId = "course_csc13009",
        fileName = name,
        storagePath = "users/$ownerUid/documents/$id/original.${name.substringAfterLast('.')}",
        mimeType = mime,
        sizeBytes = 1024L,
        status = status,
        createdAt = 1000L,
        updatedAt = 1000L,
    )
}
