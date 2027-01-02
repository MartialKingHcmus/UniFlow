package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningFileRepository
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentFilter
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentSort
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.repository.DocumentRepository
import vn.hcmus.uniflow.feature.learning.domain.storage.UploadState
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveDocumentsUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.RenameDocumentUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.RetryUploadUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.UploadDocumentUseCase
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryEffect
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryUiState
import vn.hcmus.uniflow.feature.learning.ui.state.SelectedUploadInput

class DocumentLibraryViewModelTest {

    private lateinit var tempCacheDir: File

    @Before
    fun setUp() {
        tempCacheDir = File(System.getProperty("java.io.tmpdir"), "uniflow_vm_test_${System.nanoTime()}")
        tempCacheDir.mkdirs()
        MockSession.reset()
    }

    @After
    fun tearDown() {
        MockSession.reset()
        tempCacheDir.deleteRecursively()
    }

    private fun createViewModel(
        courseId: String = "course_csc13009",
        behaviorProvider: () -> FakeBehavior = { FakeBehavior(delayMs = 0L, uploadStepDelayMs = 0L) },
        documentRepository: DocumentRepository = FakeDocumentRepository(behaviorProvider = behaviorProvider),
        scope: CoroutineScope,
    ): DocumentLibraryViewModel {
        val fileRepo = FakeLearningFileRepository(
            cacheRootProvider = { tempCacheDir },
            uidProvider = { MockSession.currentUid },
            failUploadProvider = { behaviorProvider().failUpload },
            failDeleteProvider = { behaviorProvider().failDelete },
            stepDelayMsProvider = { behaviorProvider().uploadStepDelayMs },
        )
        val uploadUseCase = UploadDocumentUseCase(documentRepository, fileRepo)
        return DocumentLibraryViewModel(
            courseId = courseId,
            observeDocumentsUseCase = ObserveDocumentsUseCase(documentRepository),
            uploadDocumentUseCase = uploadUseCase,
            retryUploadUseCase = RetryUploadUseCase(uploadUseCase),
            renameDocumentUseCase = RenameDocumentUseCase(documentRepository),
            deleteDocumentUseCase = DeleteDocumentUseCase(documentRepository, fileRepo),
            showMockBanner = true,
            searchDebounceMs = 0L,
            externalScope = scope,
        )
    }

    @Test
    fun `starts Loading then emits Success with READY documents only`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val backing = FakeDocumentRepository(behaviorProvider = { FakeBehavior(delayMs = 0L) })
        val gatedRepo = object : DocumentRepository by backing {
            override fun observeReadyDocuments(courseId: String): Flow<Result<List<DocumentItem>>> = flow {
                gate.await()
                backing.observeReadyDocuments(courseId).collect { emit(it) }
            }
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(documentRepository = gatedRepo, scope = scope)
            assertTrue(vm.uiState.value is DocumentLibraryUiState.Loading)

            gate.complete(Unit)

            val success = vm.uiState.value as DocumentLibraryUiState.Success
            assertEquals(5, success.documents.size)
            assertTrue(success.showMockBanner)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `empty course shows NO_DOCUMENTS and filter miss shows NO_FILTERED_RESULTS`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val emptyCourseVm = createViewModel(courseId = "course_csc10008", scope = scope)
            val noDocs = emptyCourseVm.uiState.value as DocumentLibraryUiState.Empty
            assertEquals(DocumentLibraryEmptyReason.NO_DOCUMENTS, noDocs.reason)

            val vm = createViewModel(courseId = "course_csc13009", scope = scope)
            vm.onEvent(DocumentLibraryUiEvent.SearchQueryChanged("khong_ton_tai"))
            val noMatch = vm.uiState.value as DocumentLibraryUiState.Empty
            assertEquals(DocumentLibraryEmptyReason.NO_FILTERED_RESULTS, noMatch.reason)

            vm.onEvent(DocumentLibraryUiEvent.ClearSearchAndFilter)
            assertTrue(vm.uiState.value is DocumentLibraryUiState.Success)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `filter, search, and sort update Success list deterministically`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(courseId = "course_csc13009", scope = scope)

            vm.onEvent(DocumentLibraryUiEvent.FilterSelected(DocumentFilter.PDF))
            val pdfOnly = vm.uiState.value as DocumentLibraryUiState.Success
            assertEquals(listOf("doc_005", "doc_001"), pdfOnly.documents.map { it.documentId })

            vm.onEvent(DocumentLibraryUiEvent.SortSelected(DocumentSort.OLDEST))
            val oldestPdf = vm.uiState.value as DocumentLibraryUiState.Success
            assertEquals(listOf("doc_001", "doc_005"), oldestPdf.documents.map { it.documentId })

            vm.onEvent(DocumentLibraryUiEvent.FilterSelected(DocumentFilter.ALL))
            vm.onEvent(DocumentLibraryUiEvent.SearchQueryChanged("de cuong"))
            val matched = vm.uiState.value as DocumentLibraryUiState.Success
            assertEquals(listOf("doc_004"), matched.documents.map { it.documentId })
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `error state recovers on RetryLoad`() = runBlocking {
        var behavior = FakeBehavior(failLoad = true, delayMs = 0L, uploadStepDelayMs = 0L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(behaviorProvider = { behavior }, scope = scope)
            val err = vm.uiState.value as DocumentLibraryUiState.Error
            assertEquals(LearningErrorCode.UNAVAILABLE, err.errorCode)

            behavior = FakeBehavior(failLoad = false, delayMs = 0L, uploadStepDelayMs = 0L)
            vm.onEvent(DocumentLibraryUiEvent.RetryLoad)
            val recovered = vm.uiState.value as DocumentLibraryUiState.Success
            assertEquals(5, recovered.documents.size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `immediate launch tracks a failed upload and retries the same document`() = runBlocking {
        var behavior = FakeBehavior(failUpload = true, delayMs = 0L, uploadStepDelayMs = 0L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(behaviorProvider = { behavior }, scope = scope)
            val bytes = "sample".toByteArray()
            val input = SelectedUploadInput("sample.txt", "text/plain", bytes.size.toLong(), bytes) {
                ByteArrayInputStream(bytes)
            }
            vm.onEvent(DocumentLibraryUiEvent.UploadSelected(input))
            val failed = withTimeout(5000) {
                vm.uiState.first { it.uploads.singleOrNull()?.state is UploadState.Failed }
            }
            val id = failed.uploads.single().documentId
            behavior = behavior.copy(failUpload = false)
            vm.onEvent(DocumentLibraryUiEvent.RetryUpload(id))
            withTimeout(5000) {
                vm.uiState.first { state ->
                    state is DocumentLibraryUiState.Success && state.uploads.isEmpty() &&
                        state.documents.singleOrNull { it.documentId == id }?.fileName == input.fileName
                }
            }
            Unit
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `action failures emit Snackbar without breaking main Success state`() = runBlocking {
        var behavior = FakeBehavior(failDelete = true, delayMs = 0L, uploadStepDelayMs = 0L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(behaviorProvider = { behavior }, scope = scope)
            val effects = Channel<DocumentLibraryEffect>(Channel.UNLIMITED)
            suspend fun nextEffect() = withTimeout(5000) { effects.receive() }
            val collector = launch(Dispatchers.Unconfined) {
                vm.effects.collect { effects.send(it) }
            }

            // Invalid upload shows Snackbar and keeps Success intact
            vm.onEvent(
                DocumentLibraryUiEvent.UploadSelected(
                    SelectedUploadInput(
                        fileName = "bad.exe",
                        mimeType = "application/x-msdownload",
                        sizeBytes = 100L,
                        openInputStream = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) },
                    )
                )
            )
            assertTrue(vm.uiState.value is DocumentLibraryUiState.Success)
            assertTrue(nextEffect() is DocumentLibraryEffect.ShowSnackbar)

            // Failed delete shows Retry snackbar without crashing main list
            val targetDoc = MockSeed.documents.first { it.documentId == "doc_001" }
            vm.onEvent(DocumentLibraryUiEvent.RequestDelete(targetDoc))
            vm.onEvent(DocumentLibraryUiEvent.ConfirmDelete("doc_001"))
            val snackbar = nextEffect() as DocumentLibraryEffect.ShowSnackbar
            assertEquals("Thử lại", snackbar.actionLabel)
            assertEquals("doc_001", snackbar.retryDeleteDocumentId)
            assertTrue(vm.uiState.value is DocumentLibraryUiState.Success)

            // Retry delete succeeds once failDelete is cleared
            behavior = behavior.copy(failDelete = false)
            vm.onEvent(DocumentLibraryUiEvent.RetryDelete("doc_001"))
            // DELETING already hides the row. Wait for storage deletion before navigating.
            assertEquals(DocumentLibraryEffect.ShowSnackbar("Đã xóa tài liệu"), nextEffect())
            val afterDelete = vm.uiState.value as DocumentLibraryUiState.Success
            assertEquals(4, afterDelete.documents.size)
            assertTrue(afterDelete.documents.none { it.documentId == "doc_001" })

            // Document click emits viewer navigation effect
            vm.onEvent(DocumentLibraryUiEvent.DocumentClicked("doc_002"))
            assertEquals(DocumentLibraryEffect.NavigateToDocumentViewer("doc_002"), nextEffect())
            collector.cancel()
        } finally {
            scope.cancel()
        }
    }
}
