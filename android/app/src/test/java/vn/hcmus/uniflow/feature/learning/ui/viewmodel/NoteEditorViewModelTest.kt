package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningRepository
import vn.hcmus.uniflow.feature.learning.domain.model.MarkdownFormat
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveDocumentsUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveNoteUseCase
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorEffect
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorUiState

class NoteEditorViewModelTest {

    @After
    fun tearDown() {
        MockSession.reset()
    }

    private fun createViewModel(
        courseId: String = "course_csc13009",
        noteIdArg: String = NotesViewModel.NEW_NOTE_ID,
        initialDocumentId: String? = null,
        behaviorProvider: () -> FakeBehavior = { FakeBehavior(delayMs = 0L, noteDelayMs = 0L) },
        savedStateHandle: SavedStateHandle? = null,
        scope: CoroutineScope,
    ): NoteEditorViewModel {
        val learningRepo = FakeLearningRepository(behaviorProvider = behaviorProvider)
        val docRepo = FakeDocumentRepository(behaviorProvider = behaviorProvider)
        return NoteEditorViewModel(
            courseId = courseId,
            noteIdArg = noteIdArg,
            initialDocumentId = initialDocumentId,
            learningRepository = learningRepo,
            observeDocumentsUseCase = ObserveDocumentsUseCase(docRepo),
            saveNoteUseCase = SaveNoteUseCase(learningRepo),
            savedStateHandle = savedStateHandle,
            isOfflineProvider = { behaviorProvider().offline },
            showMockBanner = true,
            externalScope = scope,
        )
    }

    @Test
    fun `preserves draft content and title when save fails and retries cleanly`() = runBlocking {
        var behavior = FakeBehavior(failNoteSave = true, delayMs = 0L, noteDelayMs = 0L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(behaviorProvider = { behavior }, scope = scope)
            vm.uiState.first { it is NoteEditorUiState.Editing }

            vm.onEvent(NoteEditorUiEvent.TitleChanged("Bản nháp quan trọng"))
            vm.onEvent(NoteEditorUiEvent.ContentChanged("Nội dung không được mất", 23, 23))
            vm.onEvent(NoteEditorUiEvent.SaveClicked)

            val afterFailure = vm.uiState.value as NoteEditorUiState.Editing
            assertNotNull(afterFailure.inlineError)
            assertEquals("Bản nháp quan trọng", afterFailure.title)
            assertEquals("Nội dung không được mất", afterFailure.content)
            assertTrue(afterFailure.isDirty)

            behavior = behavior.copy(failNoteSave = false)
            vm.onEvent(NoteEditorUiEvent.SaveClicked)
            val afterRetry = vm.uiState.first { it is NoteEditorUiState.Editing && !it.isSaving && !it.isDirty }
                as NoteEditorUiState.Editing
            assertEquals("Bản nháp quan trọng", afterRetry.title)
            assertFalse(afterRetry.isDirty)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `prompts unsaved dialog on back when dirty and applies markdown toolbar`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(scope = scope)
            vm.uiState.first { it is NoteEditorUiState.Editing }

            val effects = mutableListOf<NoteEditorEffect>()
            val collector = launch(Dispatchers.Unconfined) {
                vm.effects.collect { effects.add(it) }
            }

            vm.onEvent(NoteEditorUiEvent.ContentChanged("Hello", 0, 5))
            vm.onEvent(NoteEditorUiEvent.FormatClicked(MarkdownFormat.BOLD, 0, 5))
            val formatted = vm.uiState.value as NoteEditorUiState.Editing
            assertEquals("**Hello**", formatted.content)

            vm.onEvent(NoteEditorUiEvent.AttemptNavigateBack)
            assertTrue((vm.uiState.value as NoteEditorUiState.Editing).showUnsavedDialog)

            vm.onEvent(NoteEditorUiEvent.DiscardAndNavigateBack)
            assertEquals(NoteEditorEffect.NavigateBack, effects.last())
            collector.cancel()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `new note pre-links documentId and detects unavailable linked document`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val newLinkedVm = createViewModel(
                courseId = "course_csc13009",
                noteIdArg = NotesViewModel.NEW_NOTE_ID,
                initialDocumentId = "doc_001",
                scope = scope,
            )
            val newEditing = newLinkedVm.uiState.first {
                it is NoteEditorUiState.Editing && it.availableDocuments.isNotEmpty()
            } as NoteEditorUiState.Editing
            assertEquals("doc_001", newEditing.documentId)
            assertTrue(newEditing.isLinkedDocumentAvailable)
            assertEquals("Chuong_01_Jetpack_Compose.pdf", newEditing.linkedDocumentName)

            // note_008 in course_csc10008 links to doc_401 (status = FAILED -> unavailable)
            val unavailableVm = createViewModel(
                courseId = "course_csc10008",
                noteIdArg = "note_008",
                scope = scope,
            )
            val unavailableState = unavailableVm.uiState.first {
                it is NoteEditorUiState.Editing && !it.isLinkedDocumentAvailable
            } as NoteEditorUiState.Editing
            assertEquals("doc_401", unavailableState.documentId)
            assertEquals("Tài liệu không còn khả dụng", unavailableState.linkedDocumentName)
        } finally {
            scope.cancel()
        }
    }
}
