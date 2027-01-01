package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.data.datasource.local.AndroidExternalDocumentOpener
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentStatus
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerException
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason
import vn.hcmus.uniflow.feature.learning.domain.repository.PdfPageSource
import vn.hcmus.uniflow.feature.learning.domain.repository.PdfPageSourceFactory
import vn.hcmus.uniflow.feature.learning.domain.usecase.PrepareDocumentForViewingUseCase
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentViewerUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentViewerUiState

class DocumentViewerViewModelTest {

    private lateinit var tempCacheDir: File

    @Before
    fun setUp() {
        tempCacheDir = File(System.getProperty("java.io.tmpdir"), "uniflow_viewer_vm_${System.nanoTime()}")
        tempCacheDir.mkdirs()
        MockSession.reset()
    }

    @After
    fun tearDown() {
        MockSession.reset()
        tempCacheDir.deleteRecursively()
    }

    private class FakePdfPageSource(
        override val pageCount: Int,
        private val name: String = "bitmap",
        private val beforeRender: suspend () -> Unit = {},
    ) : PdfPageSource<String> {
        var closed: Boolean = false
            private set

        override suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Result<String> {
            beforeRender()
            return Result.success("${name}_page_${pageIndex}_w$targetWidthPx")
        }

        override fun close() {
            closed = true
        }
    }

    private fun createViewModel(
        docId: String,
        docs: List<DocumentItem>,
        pageSourceFactory: PdfPageSourceFactory<String>,
        pdfPageCountProvider: suspend (File) -> Result<Int>,
        behaviorProvider: () -> FakeBehavior = { FakeBehavior(delayMs = 0L) },
        savedStateHandle: SavedStateHandle? = null,
        scope: CoroutineScope,
    ): BaseDocumentViewerViewModel<String> {
        val docRepo = FakeDocumentRepository(behaviorProvider = behaviorProvider, initialDocuments = docs)
        val fileRepo = FakeLearningFileRepository(
            cacheRootProvider = { tempCacheDir },
            uidProvider = { MockSession.currentUid },
            assetStreamProvider = { ByteArrayInputStream("%PDF-1.4 mock".toByteArray()) },
            failOpenProvider = { behaviorProvider().failOpen },
            missingFileProvider = { behaviorProvider().missingFile },
            corruptPdfProvider = { behaviorProvider().corruptPdf },
        )
        val prepareUseCase = PrepareDocumentForViewingUseCase(
            documentRepository = docRepo,
            fileRepository = fileRepo,
            pdfPageCountProvider = pdfPageCountProvider,
        )
        return BaseDocumentViewerViewModel(
            documentId = docId,
            prepareDocumentForViewingUseCase = prepareUseCase,
            pdfPageSourceFactory = pageSourceFactory,
            externalDocumentOpener = AndroidExternalDocumentOpener(),
            savedStateHandle = savedStateHandle,
            showMockBanner = true,
            externalScope = scope,
        )
    }

    @Test
    fun `transitions Loading to Success, renders pages with LRU cache, and closes source on cleanup`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val fakeSource = FakePdfPageSource(pageCount = 8)
        val factory = object : PdfPageSourceFactory<String> {
            override suspend fun open(file: File): Result<PdfPageSource<String>> = Result.success(fakeSource)
        }
        val doc = pdfDoc("doc_pdf")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(
                docId = "doc_pdf",
                docs = listOf(doc),
                pageSourceFactory = factory,
                pdfPageCountProvider = {
                    gate.await()
                    Result.success(8)
                },
                scope = scope,
            )

            assertTrue(vm.uiState.value is DocumentViewerUiState.Loading)
            gate.complete(Unit)

            val success = vm.uiState.first { it !is DocumentViewerUiState.Loading } as DocumentViewerUiState.Success
            assertEquals(8, success.pageCount)
            assertEquals("bitmap_page_0_w1080", vm.renderPdfPage(0, 1080).getOrThrow())
            assertEquals("bitmap_page_0_w1440", vm.renderPdfPage(0, 1440).getOrThrow())
            assertEquals("bitmap_page_0_w1080", vm.renderPdfPage(0, 1080).getOrThrow())
            assertEquals(2, vm.cachedPageCount())

            vm.closeResources()
            assertTrue(fakeSource.closed)
            assertEquals(0, vm.cachedPageCount())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `zero-page PDF transitions to Empty state`() = runBlocking {
        val fakeSource = FakePdfPageSource(pageCount = 0)
        val factory = object : PdfPageSourceFactory<String> {
            override suspend fun open(file: File): Result<PdfPageSource<String>> = Result.success(fakeSource)
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(
                docId = "doc_empty_pdf",
                docs = listOf(pdfDoc("doc_empty_pdf")),
                pageSourceFactory = factory,
                pdfPageCountProvider = { Result.success(0) },
                scope = scope,
            )
            val settled = vm.uiState.first { it !is DocumentViewerUiState.Loading }
            assertTrue(settled is DocumentViewerUiState.Empty)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `password-protected and corrupt PDFs surface specific Vietnamese Error messages`() = runBlocking {
        val passwordFactory = object : PdfPageSourceFactory<String> {
            override suspend fun open(file: File): Result<PdfPageSource<String>> = Result.failure(
                ViewerException(
                    ViewerFailureReason.PASSWORD_PROTECTED_PDF,
                    "Tệp PDF được bảo vệ bằng mật khẩu, chưa hỗ trợ xem.",
                )
            )
        }
        val corruptFactory = object : PdfPageSourceFactory<String> {
            override suspend fun open(file: File): Result<PdfPageSource<String>> = Result.failure(
                ViewerException(
                    ViewerFailureReason.CORRUPT_PDF,
                    "Tệp PDF bị hỏng hoặc không đúng định dạng.",
                )
            )
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val pwdVm = createViewModel(
                docId = "doc_pwd",
                docs = listOf(pdfDoc("doc_pwd")),
                pageSourceFactory = passwordFactory,
                pdfPageCountProvider = {
                    Result.failure(
                        ViewerException(
                            ViewerFailureReason.PASSWORD_PROTECTED_PDF,
                            "Tệp PDF được bảo vệ bằng mật khẩu, chưa hỗ trợ xem.",
                        )
                    )
                },
                scope = scope,
            )
            val pwdErr = pwdVm.uiState.first { it !is DocumentViewerUiState.Loading } as DocumentViewerUiState.Error
            assertEquals(ViewerFailureReason.PASSWORD_PROTECTED_PDF, pwdErr.reason)
            assertTrue(pwdErr.message.contains("mật khẩu"))

            val corruptVm = createViewModel(
                docId = "doc_bad",
                docs = listOf(pdfDoc("doc_bad")),
                pageSourceFactory = corruptFactory,
                pdfPageCountProvider = {
                    Result.failure(
                        ViewerException(
                            ViewerFailureReason.CORRUPT_PDF,
                            "Tệp PDF bị hỏng hoặc không đúng định dạng.",
                        )
                    )
                },
                scope = scope,
            )
            val corruptErr = corruptVm.uiState.first { it !is DocumentViewerUiState.Loading } as DocumentViewerUiState.Error
            assertEquals(ViewerFailureReason.CORRUPT_PDF, corruptErr.reason)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `SavedStateHandle preserves page index and zoom scale across recreation`() = runBlocking {
        val savedState = SavedStateHandle()
        val fakeSource = FakePdfPageSource(pageCount = 8)
        val factory = object : PdfPageSourceFactory<String> {
            override suspend fun open(file: File): Result<PdfPageSource<String>> = Result.success(fakeSource)
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm1 = createViewModel(
                docId = "doc_rot",
                docs = listOf(pdfDoc("doc_rot")),
                pageSourceFactory = factory,
                pdfPageCountProvider = { Result.success(8) },
                savedStateHandle = savedState,
                scope = scope,
            )
            vm1.uiState.first { it !is DocumentViewerUiState.Loading }
            vm1.onEvent(DocumentViewerUiEvent.JumpToPage(5))
            vm1.onEvent(DocumentViewerUiEvent.ZoomIn)
            vm1.onEvent(DocumentViewerUiEvent.ZoomIn)

            val vm2 = createViewModel(
                docId = "doc_rot",
                docs = listOf(pdfDoc("doc_rot")),
                pageSourceFactory = factory,
                pdfPageCountProvider = { Result.success(8) },
                savedStateHandle = savedState,
                scope = scope,
            )
            val restored = vm2.uiState.first { it !is DocumentViewerUiState.Loading } as DocumentViewerUiState.Success
            assertEquals(4, restored.currentPage)
            assertEquals(2.0f, restored.zoomScale, 0.001f)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `retry and back discard in-flight PDF renders`() = runBlocking {
        val firstStarted = CompletableDeferred<Unit>()
        val firstRender = CompletableDeferred<Unit>()
        val secondStarted = CompletableDeferred<Unit>()
        val secondRender = CompletableDeferred<Unit>()
        val oldSource = FakePdfPageSource(3, "old") { firstStarted.complete(Unit); firstRender.await() }
        val newSource = FakePdfPageSource(3, "new") { secondStarted.complete(Unit); secondRender.await() }
        var opens = 0
        var failOpen = true
        val factory = object : PdfPageSourceFactory<String> {
            override suspend fun open(file: File): Result<PdfPageSource<String>> =
                Result.success(if (opens++ == 0) oldSource else newSource)
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(
                docId = "doc_pdf",
                docs = listOf(pdfDoc("doc_pdf")),
                pageSourceFactory = factory,
                pdfPageCountProvider = { Result.success(3) },
                behaviorProvider = { FakeBehavior(delayMs = 0L, failOpen = failOpen) },
                scope = scope,
            )
            withTimeout(5_000) {
                val failure = vm.uiState.first { it is DocumentViewerUiState.Error } as DocumentViewerUiState.Error
                assertEquals(ViewerFailureReason.UNAVAILABLE, failure.reason)

                failOpen = false
                vm.onEvent(DocumentViewerUiEvent.Retry)
                val beforeRetry = vm.uiState.first { it is DocumentViewerUiState.Success } as DocumentViewerUiState.Success
                val oldRender = async { vm.renderPdfPage(0, 1080) }
                firstStarted.await()

                vm.onEvent(DocumentViewerUiEvent.Retry)
                val afterRetry = vm.uiState.first {
                    it is DocumentViewerUiState.Success && it.renderGeneration != beforeRetry.renderGeneration
                }
                assertTrue(afterRetry is DocumentViewerUiState.Success)
                assertTrue(oldSource.closed)
                firstRender.complete(Unit)
                assertTrue(oldRender.await().isFailure)
                assertEquals(0, vm.cachedPageCount())

                val delayed = async { vm.renderPdfPage(0, 1440) }
                secondStarted.await()
                vm.closeResources()
                secondRender.complete(Unit)
                assertTrue(newSource.closed)
                assertTrue(delayed.await().isFailure)
                assertEquals(0, vm.cachedPageCount())
            }
        } finally {
            scope.cancel()
        }
    }

    private fun pdfDoc(id: String): DocumentItem = DocumentItem(
        documentId = id,
        ownerUid = MockSession.DEFAULT_UID,
        courseId = "course_csc13009",
        fileName = "$id.pdf",
        storagePath = "users/${MockSession.DEFAULT_UID}/documents/$id/original.pdf",
        mimeType = "application/pdf",
        sizeBytes = 2048L,
        status = DocumentStatus.READY,
        createdAt = 1000L,
        updatedAt = 1000L,
    )
}
