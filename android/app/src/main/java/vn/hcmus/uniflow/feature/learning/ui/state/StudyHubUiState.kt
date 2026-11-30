package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.LearningHistoryEntry
import vn.hcmus.uniflow.feature.learning.domain.model.QuizAttempt
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet

enum class StudyHubTab {
    FLASHCARDS,
    QUIZ,
    HISTORY,
}

enum class HistoryFilter {
    ALL,
    QUIZ,
    FLASHCARDS,
    NOTES,
}

data class FlashcardStudySession(
    val setId: String,
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
)

data class QuizTakingSession(
    val quizSet: QuizSet,
    val currentIndex: Int = 0,
    val selectedAnswers: Map<String, String> = emptyMap(),
    val elapsedSeconds: Long = 0L,
    val submittedAttempt: QuizAttempt? = null,
    val isSubmitting: Boolean = false,
    val submitRequestId: String,
)

sealed interface StudyHubContentState {
    data object Loading : StudyHubContentState

    data class Error(val message: String) : StudyHubContentState

    data class Success(
        val flashcardSets: List<FlashcardSet>,
        val quizSets: List<QuizSet>,
        val quizAttempts: List<QuizAttempt>,
        val history: List<LearningHistoryEntry>,
    ) : StudyHubContentState
}

data class StudyHubUiState(
    val courseId: String = "",
    val courseTitle: String = "Ôn tập & Lịch sử",
    val selectedTab: StudyHubTab = StudyHubTab.FLASHCARDS,
    val historyFilter: HistoryFilter = HistoryFilter.ALL,
    val showMockBanner: Boolean = true,
    val content: StudyHubContentState = StudyHubContentState.Loading,
    val activeFlashcardSession: FlashcardStudySession? = null,
    val activeQuizSession: QuizTakingSession? = null,
    val showFlashcardEditor: Boolean = false,
    val editingFlashcardSet: FlashcardSet? = null,
    val flashcardEditorError: String? = null,
    val showQuizEditor: Boolean = false,
    val editingQuizSet: QuizSet? = null,
    val quizEditorError: String? = null,
    val pendingDeleteFlashcardSet: FlashcardSet? = null,
    val pendingDeleteQuizSet: QuizSet? = null,
)
