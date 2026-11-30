package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSeed
import vn.hcmus.uniflow.feature.learning.data.datasource.local.mock.MockSession
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.model.LearningErrorCode
import vn.hcmus.uniflow.feature.learning.domain.model.LearningException
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteFlashcardSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteQuizSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveStudyHubUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveFlashcardSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveQuizSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SubmitQuizAttemptUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.UpdateFlashcardStatusUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.parseFlashcardsCsv
import vn.hcmus.uniflow.feature.learning.ui.state.FlashcardStudySession
import vn.hcmus.uniflow.feature.learning.ui.state.QuizTakingSession
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubContentState
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubEffect
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubUiState

class StudyHubViewModel(
    private val courseId: String,
    private val observeStudyHubUseCase: ObserveStudyHubUseCase,
    private val saveFlashcardSetUseCase: SaveFlashcardSetUseCase,
    private val updateFlashcardStatusUseCase: UpdateFlashcardStatusUseCase,
    private val deleteFlashcardSetUseCase: DeleteFlashcardSetUseCase,
    private val saveQuizSetUseCase: SaveQuizSetUseCase,
    private val deleteQuizSetUseCase: DeleteQuizSetUseCase,
    private val submitQuizAttemptUseCase: SubmitQuizAttemptUseCase,
    private val uidProvider: () -> String = { MockSession.currentUid },
    private val showMockBanner: Boolean = true,
    private val courseTitle: String = MockSeed.findCourseById(courseId)?.let {
        "${it.code} · Ôn tập"
    } ?: "Ôn tập & Lịch sử",
    externalScope: CoroutineScope? = null,
) : ViewModel() {

    private val scope: CoroutineScope = externalScope ?: viewModelScope

    private val _uiState = MutableStateFlow(
        StudyHubUiState(
            courseId = courseId,
            courseTitle = courseTitle,
            showMockBanner = showMockBanner,
        )
    )
    val uiState: StateFlow<StudyHubUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<StudyHubEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<StudyHubEffect> = _effects.asSharedFlow()

    private var observeJob: Job? = null

    init {
        observeData()
    }

    fun onEvent(event: StudyHubUiEvent) {
        when (event) {
            is StudyHubUiEvent.SelectTab -> {
                _uiState.update { it.copy(selectedTab = event.tab) }
            }
            StudyHubUiEvent.Retry -> observeData()
            is StudyHubUiEvent.SelectHistoryFilter -> {
                _uiState.update { it.copy(historyFilter = event.filter) }
            }
            StudyHubUiEvent.OpenCreateFlashcardSet -> {
                _uiState.update {
                    it.copy(
                        showFlashcardEditor = true,
                        editingFlashcardSet = null,
                        flashcardEditorError = null,
                    )
                }
            }
            is StudyHubUiEvent.OpenEditFlashcardSet -> {
                _uiState.update {
                    it.copy(
                        showFlashcardEditor = true,
                        editingFlashcardSet = event.set,
                        flashcardEditorError = null,
                    )
                }
            }
            StudyHubUiEvent.DismissFlashcardEditor -> {
                _uiState.update {
                    it.copy(
                        showFlashcardEditor = false,
                        editingFlashcardSet = null,
                        flashcardEditorError = null,
                    )
                }
            }
            is StudyHubUiEvent.SaveFlashcardSet -> saveFlashcardSet(event.title, event.cards)
            is StudyHubUiEvent.ImportFlashcardsCsv -> importFlashcardsCsv(event.title, event.csvText)
            is StudyHubUiEvent.RequestDeleteFlashcardSet -> {
                _uiState.update { it.copy(pendingDeleteFlashcardSet = event.set) }
            }
            StudyHubUiEvent.DismissDeleteFlashcardSet -> {
                _uiState.update { it.copy(pendingDeleteFlashcardSet = null) }
            }
            StudyHubUiEvent.ConfirmDeleteFlashcardSet -> confirmDeleteFlashcardSet()
            is StudyHubUiEvent.StartFlashcardStudy -> {
                _uiState.update {
                    it.copy(activeFlashcardSession = FlashcardStudySession(setId = event.setId))
                }
            }
            StudyHubUiEvent.FlipFlashcard -> {
                _uiState.update { state ->
                    val session = state.activeFlashcardSession ?: return@update state
                    state.copy(activeFlashcardSession = session.copy(isFlipped = !session.isFlipped))
                }
            }
            is StudyHubUiEvent.MarkFlashcardStatus -> markCurrentFlashcard(event.status)
            StudyHubUiEvent.NextFlashcard -> moveFlashcardIndex(delta = 1)
            StudyHubUiEvent.PrevFlashcard -> moveFlashcardIndex(delta = -1)
            StudyHubUiEvent.ExitFlashcardStudy -> {
                _uiState.update { it.copy(activeFlashcardSession = null) }
            }
            StudyHubUiEvent.OpenCreateQuizSet -> {
                _uiState.update {
                    it.copy(
                        showQuizEditor = true,
                        editingQuizSet = null,
                        quizEditorError = null,
                    )
                }
            }
            is StudyHubUiEvent.OpenEditQuizSet -> {
                _uiState.update {
                    it.copy(
                        showQuizEditor = true,
                        editingQuizSet = event.quizSet,
                        quizEditorError = null,
                    )
                }
            }
            StudyHubUiEvent.DismissQuizEditor -> {
                _uiState.update {
                    it.copy(
                        showQuizEditor = false,
                        editingQuizSet = null,
                        quizEditorError = null,
                    )
                }
            }
            is StudyHubUiEvent.SaveQuizSet -> saveQuizSet(event.title, event.questions)
            is StudyHubUiEvent.RequestDeleteQuizSet -> {
                _uiState.update { it.copy(pendingDeleteQuizSet = event.quizSet) }
            }
            StudyHubUiEvent.DismissDeleteQuizSet -> {
                _uiState.update { it.copy(pendingDeleteQuizSet = null) }
            }
            StudyHubUiEvent.ConfirmDeleteQuizSet -> confirmDeleteQuizSet()
            is StudyHubUiEvent.StartQuiz -> {
                _uiState.update {
                    it.copy(
                        activeQuizSession = QuizTakingSession(
                            quizSet = event.quizSet,
                            submitRequestId = "req_quiz_${UUID.randomUUID()}",
                        )
                    )
                }
            }
            is StudyHubUiEvent.SelectQuizAnswer -> {
                _uiState.update { state ->
                    val session = state.activeQuizSession ?: return@update state
                    if (session.submittedAttempt != null) return@update state
                    state.copy(
                        activeQuizSession = session.copy(
                            selectedAnswers = session.selectedAnswers + (event.questionId to event.answer)
                        )
                    )
                }
            }
            StudyHubUiEvent.NextQuizQuestion -> moveQuizIndex(delta = 1)
            StudyHubUiEvent.PrevQuizQuestion -> moveQuizIndex(delta = -1)
            StudyHubUiEvent.TickQuizTimer -> {
                _uiState.update { state ->
                    val session = state.activeQuizSession ?: return@update state
                    if (session.submittedAttempt != null || session.isSubmitting) return@update state
                    state.copy(
                        activeQuizSession = session.copy(elapsedSeconds = session.elapsedSeconds + 1L)
                    )
                }
            }
            StudyHubUiEvent.SubmitQuiz -> submitQuiz()
            StudyHubUiEvent.ExitQuiz -> {
                _uiState.update { it.copy(activeQuizSession = null) }
            }
        }
    }

    private fun observeData() {
        observeJob?.cancel()
        _uiState.update { it.copy(content = StudyHubContentState.Loading) }
        observeJob = scope.launch {
            observeStudyHubUseCase(courseId).collect { result ->
                result.fold(
                    onSuccess = { data ->
                        _uiState.update { state ->
                            state.copy(
                                content = StudyHubContentState.Success(
                                    flashcardSets = data.flashcardSets,
                                    quizSets = data.quizSets,
                                    quizAttempts = data.quizAttempts,
                                    history = data.history,
                                )
                            )
                        }
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                content = StudyHubContentState.Error(
                                    message = mapErrorMessage(error)
                                )
                            )
                        }
                    },
                )
            }
        }
    }

    private fun saveFlashcardSet(title: String, cards: List<FlashcardItem>) {
        val editing = _uiState.value.editingFlashcardSet
        val set = FlashcardSet(
            setId = editing?.setId ?: "fc_set_${UUID.randomUUID()}",
            ownerUid = editing?.ownerUid ?: uidProvider(),
            courseId = courseId,
            documentId = editing?.documentId,
            title = title,
            cards = cards,
            createdAt = editing?.createdAt ?: 0L,
            updatedAt = 0L,
        )
        scope.launch {
            saveFlashcardSetUseCase(set).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            showFlashcardEditor = false,
                            editingFlashcardSet = null,
                            flashcardEditorError = null,
                        )
                    }
                    _effects.tryEmit(
                        StudyHubEffect.ShowSnackbar(
                            if (editing == null) "Đã tạo bộ flashcard mới." else "Đã cập nhật bộ flashcard."
                        )
                    )
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(flashcardEditorError = mapErrorMessage(error))
                    }
                },
            )
        }
    }

    private fun importFlashcardsCsv(title: String, csvText: String) {
        val parsed = parseFlashcardsCsv(csvText)
        parsed.fold(
            onSuccess = { cards -> saveFlashcardSet(title, cards) },
            onFailure = { error ->
                _uiState.update {
                    it.copy(flashcardEditorError = mapErrorMessage(error))
                }
            },
        )
    }

    private fun confirmDeleteFlashcardSet() {
        val target = _uiState.value.pendingDeleteFlashcardSet ?: return
        _uiState.update { it.copy(pendingDeleteFlashcardSet = null) }
        scope.launch {
            deleteFlashcardSetUseCase(target.setId).fold(
                onSuccess = {
                    _effects.tryEmit(StudyHubEffect.ShowSnackbar("Đã xóa bộ flashcard."))
                },
                onFailure = { error ->
                    _effects.tryEmit(StudyHubEffect.ShowSnackbar(mapErrorMessage(error)))
                },
            )
        }
    }

    private fun markCurrentFlashcard(status: FlashcardStatus) {
        val state = _uiState.value
        val session = state.activeFlashcardSession ?: return
        val content = state.content as? StudyHubContentState.Success ?: return
        val set = content.flashcardSets.firstOrNull { it.setId == session.setId } ?: return
        val card = set.cards.getOrNull(session.currentIndex) ?: return

        scope.launch {
            updateFlashcardStatusUseCase(
                setId = set.setId,
                cardId = card.cardId,
                status = status,
            ).fold(
                onSuccess = { updatedSet ->
                    val nextIndex = (session.currentIndex + 1).coerceAtMost((updatedSet.cards.size - 1).coerceAtLeast(0))
                    _uiState.update { current ->
                        current.copy(
                            activeFlashcardSession = session.copy(
                                currentIndex = nextIndex,
                                isFlipped = false,
                            )
                        )
                    }
                },
                onFailure = { error ->
                    _effects.tryEmit(StudyHubEffect.ShowSnackbar(mapErrorMessage(error)))
                },
            )
        }
    }

    private fun moveFlashcardIndex(delta: Int) {
        val state = _uiState.value
        val session = state.activeFlashcardSession ?: return
        val content = state.content as? StudyHubContentState.Success ?: return
        val set = content.flashcardSets.firstOrNull { it.setId == session.setId } ?: return
        if (set.cards.isEmpty()) return
        val nextIndex = (session.currentIndex + delta).coerceIn(0, set.cards.lastIndex)
        _uiState.update {
            it.copy(
                activeFlashcardSession = session.copy(
                    currentIndex = nextIndex,
                    isFlipped = false,
                )
            )
        }
    }

    private fun saveQuizSet(title: String, questions: List<QuizQuestion>) {
        val editing = _uiState.value.editingQuizSet
        val quizSet = QuizSet(
            quizId = editing?.quizId ?: "quiz_${UUID.randomUUID()}",
            ownerUid = editing?.ownerUid ?: uidProvider(),
            courseId = courseId,
            documentId = editing?.documentId,
            title = title,
            questions = questions,
            createdAt = editing?.createdAt ?: 0L,
            updatedAt = 0L,
        )
        scope.launch {
            saveQuizSetUseCase(quizSet).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            showQuizEditor = false,
                            editingQuizSet = null,
                            quizEditorError = null,
                        )
                    }
                    _effects.tryEmit(
                        StudyHubEffect.ShowSnackbar(
                            if (editing == null) "Đã tạo bộ quiz mới." else "Đã cập nhật bộ quiz."
                        )
                    )
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(quizEditorError = mapErrorMessage(error))
                    }
                },
            )
        }
    }

    private fun confirmDeleteQuizSet() {
        val target = _uiState.value.pendingDeleteQuizSet ?: return
        _uiState.update { it.copy(pendingDeleteQuizSet = null) }
        scope.launch {
            deleteQuizSetUseCase(target.quizId).fold(
                onSuccess = {
                    _effects.tryEmit(StudyHubEffect.ShowSnackbar("Đã xóa bộ quiz."))
                },
                onFailure = { error ->
                    _effects.tryEmit(StudyHubEffect.ShowSnackbar(mapErrorMessage(error)))
                },
            )
        }
    }

    private fun moveQuizIndex(delta: Int) {
        _uiState.update { state ->
            val session = state.activeQuizSession ?: return@update state
            if (session.quizSet.questions.isEmpty()) return@update state
            val next = (session.currentIndex + delta).coerceIn(0, session.quizSet.questions.lastIndex)
            state.copy(activeQuizSession = session.copy(currentIndex = next))
        }
    }

    private fun submitQuiz() {
        val session = _uiState.value.activeQuizSession ?: return
        if (session.isSubmitting || session.submittedAttempt != null) return

        _uiState.update { state ->
            state.copy(activeQuizSession = session.copy(isSubmitting = true))
        }
        scope.launch {
            submitQuizAttemptUseCase(
                quizSet = session.quizSet,
                answers = session.selectedAnswers,
                durationSeconds = session.elapsedSeconds,
                requestId = session.submitRequestId,
            ).fold(
                onSuccess = { attempt ->
                    _uiState.update { state ->
                        val current = state.activeQuizSession ?: return@update state
                        state.copy(
                            activeQuizSession = current.copy(
                                isSubmitting = false,
                                submittedAttempt = attempt,
                            )
                        )
                    }
                    _effects.tryEmit(
                        StudyHubEffect.ShowSnackbar("Đã nộp bài: ${attempt.scorePercent}% (${attempt.correctCount}/${attempt.totalQuestions})")
                    )
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        val current = state.activeQuizSession ?: return@update state
                        state.copy(activeQuizSession = current.copy(isSubmitting = false))
                    }
                    _effects.tryEmit(StudyHubEffect.ShowSnackbar(mapErrorMessage(error)))
                },
            )
        }
    }

    private fun mapErrorMessage(error: Throwable): String {
        val learningError = error as? LearningException
        return when (learningError?.code) {
            LearningErrorCode.UNAUTHENTICATED -> "Vui lòng đăng nhập để sử dụng tính năng ôn tập."
            LearningErrorCode.PERMISSION_DENIED -> "Bạn không có quyền truy cập dữ liệu ôn tập này."
            LearningErrorCode.NOT_FOUND -> learningError.message
            LearningErrorCode.INVALID_ARGUMENT -> learningError.message
            LearningErrorCode.RESOURCE_EXHAUSTED -> "Đã vượt giới hạn cho phép. Vui lòng thử lại sau."
            LearningErrorCode.UNAVAILABLE -> learningError.message
            null -> error.message ?: "Đã xảy ra lỗi không xác định. Vui lòng thử lại."
        }
    }
}
