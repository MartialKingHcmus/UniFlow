package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CancellationException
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
import vn.hcmus.uniflow.core.model.DocumentRef
import vn.hcmus.uniflow.core.model.FileScope
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerContent
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerException
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason
import vn.hcmus.uniflow.feature.learning.domain.storage.LearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageErrorCodes
import vn.hcmus.uniflow.feature.learning.domain.storage.StorageException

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

    @Test
    fun `cache copy failure leaves no partial file and retries with full bytes`() = runBlocking {
        val ref = DocumentRef("note", "users/${MockSession.DEFAULT_UID}/documents/note/original.txt", FileScope.PRIVATE)
        val fullContent = "Sample note"
        var failRead = true
        val repo = FakeLearningFileRepository(
            cacheRootProvider = { tempCacheDir },
            uidProvider = { MockSession.DEFAULT_UID },
            assetStreamProvider = {
                if (failRead) {
                    object : InputStream() {
                        private var started = false
                        override fun read(): Int {
                            if (started) throw IOException("interrupted")
                            started = true
                            return 'x'.code
                        }
                    }
                } else {
                    fullContent.byteInputStream()
                }
            },
        )

        val error = repo.openToCache(ref).exceptionOrNull() as StorageException
        assertEquals(StorageErrorCodes.UNAVAILABLE, error.code)
        assertTrue(tempCacheDir.walkTopDown().none { it.isFile })

        failRead = false
        val directory = tempCacheDir.resolve("documents/${MockSession.DEFAULT_UID}/note")
        val previousPartial = directory.resolve("original.txt").apply { writeText("old") }
        val readyFile = repo.openToCache(ref).getOrThrow()
        assertEquals(previousPartial, readyFile)
        assertEquals(fullContent, readyFile.readText())

        readyFile.writeText("truncated")
        assertEquals(fullContent, repo.openToCache(ref).getOrThrow().readText())
        assertEquals(listOf("original.txt"), directory.list()?.toList())
    }

    @Test
    fun `missing text cache returns retryable error and retry loads valid text`() = runBlocking {
        val doc = sampleDoc("doc_txt", MockSession.DEFAULT_UID, "note.txt", "text/plain", DocumentStatus.READY)
        val docs = FakeDocumentRepository(behaviorProvider = { behavior }, initialDocuments = listOf(doc))
        val realCache = FakeLearningFileRepository(
            cacheRootProvider = { tempCacheDir },
            uidProvider = { MockSession.currentUid },
            assetStreamProvider = { "Note text".byteInputStream() },
        )
        var removed = true
        val files = object : LearningFileRepository by realCache {
            override suspend fun openToCache(ref: DocumentRef): Result<File> {
                val file = realCache.openToCache(ref).getOrThrow()
                if (removed) assertTrue(file.delete())
                return Result.success(file)
            }
        }
        val useCase = PrepareDocumentForViewingUseCase(docs, files, { error("Not a PDF") })
        assertEquals(ViewerFailureReason.UNAVAILABLE, (useCase("doc_txt").exceptionOrNull() as ViewerException).reason)

        removed = false
        val retry = useCase("doc_txt").getOrThrow().content as ViewerContent.Text
        assertEquals("Note text", retry.content)
    }

    @Test
    fun `cached read cancellation is propagated`() = runBlocking {
        val doc = sampleDoc("doc_txt", MockSession.DEFAULT_UID, "note.txt", "text/plain", DocumentStatus.READY)
        val docs = FakeDocumentRepository(behaviorProvider = { behavior }, initialDocuments = listOf(doc))
        val cache = FakeLearningFileRepository(cacheRootProvider = { tempCacheDir }, uidProvider = { MockSession.currentUid })
        val files = object : LearningFileRepository by cache {
            override suspend fun openToCache(ref: DocumentRef): Result<File> =
                Result.failure(CancellationException("closed"))
        }
        val useCase = PrepareDocumentForViewingUseCase(docs, files, { error("Not a PDF") })
        try {
            useCase("doc_txt")
            throw AssertionError("Expected cancellation")
        } catch (error: CancellationException) {
            assertEquals("closed", error.message)
        }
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
