package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vn.hcmus.uniflow.feature.learning.data.repository.FakeBehavior
import vn.hcmus.uniflow.feature.learning.data.repository.FakeLearningRepository
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardItem
import vn.hcmus.uniflow.feature.learning.domain.model.FlashcardStatus
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestion
import vn.hcmus.uniflow.feature.learning.domain.model.QuizQuestionType
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteFlashcardSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.DeleteQuizSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.ObserveStudyHubUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveFlashcardSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SaveQuizSetUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.SubmitQuizAttemptUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.UpdateFlashcardStatusUseCase
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubContentState
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubUiEvent

class StudyHubViewModelTest {
    private fun createViewModel(
        scope: CoroutineScope,
        behaviorProvider: () -> FakeBehavior = { FakeBehavior(delayMs = 0L, noteDelayMs = 0L) },
    ): StudyHubViewModel {
        val repo = FakeLearningRepository(behaviorProvider = behaviorProvider)
        return StudyHubViewModel(
            courseId = "course_csc13009",
            observeStudyHubUseCase = ObserveStudyHubUseCase(repo),
            saveFlashcardSetUseCase = SaveFlashcardSetUseCase(repo),
            updateFlashcardStatusUseCase = UpdateFlashcardStatusUseCase(repo),
            deleteFlashcardSetUseCase = DeleteFlashcardSetUseCase(repo),
            saveQuizSetUseCase = SaveQuizSetUseCase(repo),
            deleteQuizSetUseCase = DeleteQuizSetUseCase(repo),
            submitQuizAttemptUseCase = SubmitQuizAttemptUseCase(repo),
            externalScope = scope,
        )
    }

    private suspend fun awaitSuccess(vm: StudyHubViewModel): StudyHubContentState.Success {
        repeat(50) {
            val content = vm.uiState.value.content
            if (content is StudyHubContentState.Success) return content
            delay(10L)
        }
        error("Timed out waiting for StudyHubContentState.Success, got ${vm.uiState.value.content}")
    }

    @Test
    fun `loads study hub data and flips and marks flashcard`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(scope)
            val initial = awaitSuccess(vm)
            assertTrue(initial.flashcardSets.isNotEmpty())
            val firstSet = initial.flashcardSets.first()

            vm.onEvent(StudyHubUiEvent.StartFlashcardStudy(firstSet.setId))
            assertEquals(false, vm.uiState.value.activeFlashcardSession?.isFlipped)

            vm.onEvent(StudyHubUiEvent.FlipFlashcard)
            assertEquals(true, vm.uiState.value.activeFlashcardSession?.isFlipped)

            vm.onEvent(StudyHubUiEvent.MarkFlashcardStatus(FlashcardStatus.REVIEW))
            delay(50L)
            val updated = awaitSuccess(vm).flashcardSets.first { it.setId == firstSet.setId }
            assertEquals(FlashcardStatus.REVIEW, updated.cards.first().status)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `completes quiz and records attempt with score`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(scope)
            val initial = awaitSuccess(vm)
            val quiz = initial.quizSets.first()

            vm.onEvent(StudyHubUiEvent.StartQuiz(quiz))
            vm.onEvent(StudyHubUiEvent.TickQuizTimer)
            quiz.questions.forEach { q ->
                vm.onEvent(StudyHubUiEvent.SelectQuizAnswer(q.questionId, q.correctAnswer))
            }
            vm.onEvent(StudyHubUiEvent.SubmitQuiz)

            repeat(50) {
                if (vm.uiState.value.activeQuizSession?.submittedAttempt != null) return@repeat
                delay(10L)
            }
            val attempt = vm.uiState.value.activeQuizSession?.submittedAttempt
            assertNotNull(attempt)
            assertEquals(100, attempt?.scorePercent)
            assertEquals(1L, attempt?.durationSeconds)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `shows inline validation error when saving invalid flashcard or quiz`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = createViewModel(scope)
            awaitSuccess(vm)

            vm.onEvent(StudyHubUiEvent.OpenCreateFlashcardSet)
            vm.onEvent(
                StudyHubUiEvent.SaveFlashcardSet(
                    title = "Bộ thẻ lỗi",
                    cards = listOf(FlashcardItem("c1", "Chỉ có mặt trước", "")),
                )
            )
            delay(50L)
            assertNotNull(vm.uiState.value.flashcardEditorError)
            assertTrue(vm.uiState.value.showFlashcardEditor)

            vm.onEvent(StudyHubUiEvent.DismissFlashcardEditor)
            assertNull(vm.uiState.value.flashcardEditorError)

            vm.onEvent(StudyHubUiEvent.OpenCreateQuizSet)
            vm.onEvent(
                StudyHubUiEvent.SaveQuizSet(
                    title = "Quiz lỗi",
                    questions = listOf(
                        QuizQuestion(
                            questionId = "q1",
                            type = QuizQuestionType.MCQ,
                            question = "Câu hỏi",
                            options = listOf("A", "B"),
                            correctAnswer = "C",
                            explanation = "",
                            topic = "Topic",
                        )
                    ),
                )
            )
            delay(50L)
            assertNotNull(vm.uiState.value.quizEditorError)
            assertTrue(vm.uiState.value.showQuizEditor)
        } finally {
            scope.cancel()
        }
    }
}
