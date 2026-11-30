package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardSet
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizSet

sealed interface StudyHubUiEvent {
    data class SelectTab(val tab: StudyHubTab) : StudyHubUiEvent
    data object Retry : StudyHubUiEvent
    data class SelectHistoryFilter(val filter: HistoryFilter) : StudyHubUiEvent

    // Flashcards
    data object OpenCreateFlashcardSet : StudyHubUiEvent
    data class OpenEditFlashcardSet(val set: FlashcardSet) : StudyHubUiEvent
    data object DismissFlashcardEditor : StudyHubUiEvent
    data class SaveFlashcardSet(val title: String, val cards: List<FlashcardItem>) : StudyHubUiEvent
    data class ImportFlashcardsCsv(val title: String, val csvText: String) : StudyHubUiEvent
    data class RequestDeleteFlashcardSet(val set: FlashcardSet) : StudyHubUiEvent
    data object ConfirmDeleteFlashcardSet : StudyHubUiEvent
    data object DismissDeleteFlashcardSet : StudyHubUiEvent
    data class StartFlashcardStudy(val setId: String) : StudyHubUiEvent
    data object FlipFlashcard : StudyHubUiEvent
    data class MarkFlashcardStatus(val status: FlashcardStatus) : StudyHubUiEvent
    data object NextFlashcard : StudyHubUiEvent
    data object PrevFlashcard : StudyHubUiEvent
    data object ExitFlashcardStudy : StudyHubUiEvent

    // Quiz
    data object OpenCreateQuizSet : StudyHubUiEvent
    data class OpenEditQuizSet(val quizSet: QuizSet) : StudyHubUiEvent
    data object DismissQuizEditor : StudyHubUiEvent
    data class SaveQuizSet(val title: String, val questions: List<QuizQuestion>) : StudyHubUiEvent
    data class RequestDeleteQuizSet(val quizSet: QuizSet) : StudyHubUiEvent
    data object ConfirmDeleteQuizSet : StudyHubUiEvent
    data object DismissDeleteQuizSet : StudyHubUiEvent
    data class StartQuiz(val quizSet: QuizSet) : StudyHubUiEvent
    data class SelectQuizAnswer(val questionId: String, val answer: String) : StudyHubUiEvent
    data object NextQuizQuestion : StudyHubUiEvent
    data object PrevQuizQuestion : StudyHubUiEvent
    data object TickQuizTimer : StudyHubUiEvent
    data object SubmitQuiz : StudyHubUiEvent
    data object ExitQuiz : StudyHubUiEvent
}

sealed interface StudyHubEffect {
    data class ShowSnackbar(val message: String) : StudyHubEffect
}
