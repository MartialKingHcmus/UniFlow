package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeDocumentRepository
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningRepository
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.NoteFilter
import vn.hcmus.uniflow.feature.learning.domain.model.NoteItem
import vn.hcmus.uniflow.feature.learning.domain.repository.LearningRepository
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteNoteUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveDocumentsUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveNotesUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SyncPendingNotesUseCase
import vn.hcmus.uniflow.feature.learning.ui.state.NotesEffect
import vn.hcmus.uniflow.feature.learning.ui.state.NotesEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.NotesUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.NotesUiState

class NotesViewModelTest {

    @After
    fun tearDown() {
        MockSession.reset()
    }

    private fun createViewModel(
        courseId: String = "course_csc13009",
        behaviorProvider: () -> FakeBehavior = { FakeBehavior(delayMs = 0L, noteDelayMs = 0L) },
        learningRepository: LearningRepository = FakeLearningRepository(behaviorProvider = behaviorProvider),
        scope: CoroutineScope,
    ): NotesViewModel {
        val docRepo = FakeDocumentRepository(behaviorProvider = behaviorProvider)
        return NotesViewModel(
            courseId = courseId,
            observeNotesUseCase = ObserveNotesUseCase(learningRepository),
            observeDocumentsUseCase = ObserveDocumentsUseCase(docRepo),
            deleteNoteUseCase = DeleteNoteUseCase(learningRepository),
            syncPendingNotesUseCase = SyncPendingNotesUseCase(learningRepository),
            isOfflineProvider = { behaviorProvider().offline },
            showMockBanner = true,
            searchDebounceMs = 0L,
            externalScope = scope,
        )
    }

    @Test
    fun `starts Loading then transitions to Success and hides OTHER_UID notes`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val backing = FakeLearningRepository(behaviorProvider = { FakeBehavior(delayMs = 0L, noteDelayMs = 0L) })
        val gatedRepo = object : LearningRepository by backing {
            override fun observeNotes(courseId: String): Flow<Result<List<NoteItem>>> = flow {
                gate.await()
                backing.observeNotes(courseId).collect { emit(it) }
            }
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(learningRepository = gatedRepo, scope = scope)
            assertTrue(vm.uiState.value is NotesUiState.Loading)

            gate.complete(Unit)
            val success = vm.uiState.first { it !is NotesUiState.Loading } as NotesUiState.Success
            assertEquals(4, success.notes.size)
            assertTrue(success.notes.none { it.ownerUid != MockSession.DEFAULT_UID })
            assertTrue(success.showMockBanner)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `shows Empty for course without notes and NO_FILTERED_RESULTS on unmatched search`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val emptyVm = createViewModel(courseId = "course_csc14003", scope = scope)
            val noNotes = emptyVm.uiState.first { it !is NotesUiState.Loading } as NotesUiState.Empty
            assertEquals(NotesEmptyReason.NO_NOTES, noNotes.reason)

            val vm = createViewModel(courseId = "course_csc13009", scope = scope)
            vm.uiState.first { it !is NotesUiState.Loading }

            vm.onEvent(NotesUiEvent.FilterSelected(NoteFilter.Unlinked))
            val unlinked = vm.uiState.value as NotesUiState.Success
            assertEquals(listOf("note_003"), unlinked.notes.map { it.noteId })

            vm.onEvent(NotesUiEvent.SearchQueryChanged("khong_ton_tai"))
            val noMatch = vm.uiState.value as NotesUiState.Empty
            assertEquals(NotesEmptyReason.NO_FILTERED_RESULTS, noMatch.reason)

            vm.onEvent(NotesUiEvent.ClearSearchAndFilter)
            assertTrue(vm.uiState.value is NotesUiState.Success)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `error state recovers on RetryLoad and delete failure keeps Success state intact`() = runBlocking {
        var behavior = FakeBehavior(failLoad = true, failNoteDelete = true, delayMs = 0L, noteDelayMs = 0L)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(behaviorProvider = { behavior }, scope = scope)
            val err = vm.uiState.first { it !is NotesUiState.Loading } as NotesUiState.Error
            assertEquals(LearningErrorCode.UNAVAILABLE, err.errorCode)

            behavior = behavior.copy(failLoad = false)
            vm.onEvent(NotesUiEvent.RetryLoad)
            val success = vm.uiState.first { it is NotesUiState.Success } as NotesUiState.Success
            assertEquals(4, success.notes.size)

            val effects = mutableListOf<NotesEffect>()
            val collector = launch(Dispatchers.Unconfined) {
                vm.effects.collect { effects.add(it) }
            }

            val target = MockSeed.notes.first { it.noteId == "note_001" }
            vm.onEvent(NotesUiEvent.RequestDelete(target))
            vm.onEvent(NotesUiEvent.ConfirmDelete(target.noteId))

            assertTrue(vm.uiState.value is NotesUiState.Success)
            assertTrue(effects.last() is NotesEffect.ShowSnackbar)
            collector.cancel()
        } finally {
            scope.cancel()
        }
    }
}
