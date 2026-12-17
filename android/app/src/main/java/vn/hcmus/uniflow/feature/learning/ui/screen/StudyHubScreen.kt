package vn.hcmus.uniflow.feature.learning.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.ui.component.DocumentShimmer
import vn.hcmus.uniflow.feature.learning.ui.component.FlashcardSetEditorDialog
import vn.hcmus.uniflow.feature.learning.ui.component.FlashcardTabContent
import vn.hcmus.uniflow.feature.learning.ui.component.HistoryTabContent
import vn.hcmus.uniflow.feature.learning.ui.component.MockDataBanner
import vn.hcmus.uniflow.feature.learning.ui.component.QuizSetEditorDialog
import vn.hcmus.uniflow.feature.learning.ui.component.QuizTabContent
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubContentState
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubEffect
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubTab
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.StudyHubUiState
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.StudyHubViewModel

@Composable
fun StudyHubRoute(
    container: LearningContainer,
    courseId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: StudyHubViewModel = viewModel(
        key = "study_hub_${container.ownerUid}_$courseId",
        factory = container.provideStudyHubViewModelFactory(courseId),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is StudyHubEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(
                        message = effect.message,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    StudyHubScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHubScreen(
    uiState: StudyHubUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onEvent: (StudyHubUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.showFlashcardEditor) {
        FlashcardSetEditorDialog(
            initialSet = uiState.editingFlashcardSet,
            errorMessage = uiState.flashcardEditorError,
            onSaveManual = { title, cards ->
                onEvent(StudyHubUiEvent.SaveFlashcardSet(title, cards))
            },
            onImportCsv = { title, csv ->
                onEvent(StudyHubUiEvent.ImportFlashcardsCsv(title, csv))
            },
            onDismiss = { onEvent(StudyHubUiEvent.DismissFlashcardEditor) },
        )
    }

    if (uiState.showQuizEditor) {
        QuizSetEditorDialog(
            initialSet = uiState.editingQuizSet,
            errorMessage = uiState.quizEditorError,
            onSave = { title, questions ->
                onEvent(StudyHubUiEvent.SaveQuizSet(title, questions))
            },
            onDismiss = { onEvent(StudyHubUiEvent.DismissQuizEditor) },
        )
    }

    uiState.pendingDeleteFlashcardSet?.let { set ->
        AlertDialog(
            onDismissRequest = { onEvent(StudyHubUiEvent.DismissDeleteFlashcardSet) },
            title = { Text(text = "Xóa bộ Flashcards?") },
            text = { Text(text = "Bạn có chắc muốn xóa bộ thẻ \"${set.title}\"?") },
            confirmButton = {
                TextButton(onClick = { onEvent(StudyHubUiEvent.ConfirmDeleteFlashcardSet) }) {
                    Text(text = "Xóa", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(StudyHubUiEvent.DismissDeleteFlashcardSet) }) {
                    Text(text = "Hủy")
                }
            },
        )
    }

    uiState.pendingDeleteQuizSet?.let { quiz ->
        AlertDialog(
            onDismissRequest = { onEvent(StudyHubUiEvent.DismissDeleteQuizSet) },
            title = { Text(text = "Xóa bộ Quiz?") },
            text = { Text(text = "Bạn có chắc muốn xóa bộ quiz \"${quiz.title}\"?") },
            confirmButton = {
                TextButton(onClick = { onEvent(StudyHubUiEvent.ConfirmDeleteQuizSet) }) {
                    Text(text = "Xóa", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(StudyHubUiEvent.DismissDeleteQuizSet) }) {
                    Text(text = "Hủy")
                }
            },
        )
    }

    val isInActiveSession = uiState.activeFlashcardSession != null || uiState.activeQuizSession != null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text(text = "←")
                    }
                },
                title = {
                    Text(
                        text = uiState.courseTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (uiState.showMockBanner) {
                MockDataBanner()
            }

            if (!isInActiveSession) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudyHubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = uiState.selectedTab == tab,
                            onClick = { onEvent(StudyHubUiEvent.SelectTab(tab)) },
                            label = {
                                Text(
                                    text = when (tab) {
                                        StudyHubTab.FLASHCARDS -> "Flashcards"
                                        StudyHubTab.QUIZ -> "Quiz"
                                        StudyHubTab.HISTORY -> "Lịch sử"
                                    }
                                )
                            },
                        )
                    }
                }
            }

            when (val content = uiState.content) {
                StudyHubContentState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        repeat(4) { DocumentShimmer() }
                    }
                }

                is StudyHubContentState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = content.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(onClick = { onEvent(StudyHubUiEvent.Retry) }) {
                                Text(text = "Thử lại")
                            }
                        }
                    }
                }

                is StudyHubContentState.Success -> {
                    when (uiState.selectedTab) {
                        StudyHubTab.FLASHCARDS -> {
                            FlashcardTabContent(
                                sets = content.flashcardSets,
                                activeSession = uiState.activeFlashcardSession,
                                onEvent = onEvent,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        StudyHubTab.QUIZ -> {
                            QuizTabContent(
                                quizSets = content.quizSets,
                                attempts = content.quizAttempts,
                                activeSession = uiState.activeQuizSession,
                                onEvent = onEvent,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        StudyHubTab.HISTORY -> {
                            HistoryTabContent(
                                history = content.history,
                                quizAttempts = content.quizAttempts,
                                flashcardSets = content.flashcardSets,
                                selectedFilter = uiState.historyFilter,
                                onEvent = onEvent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}
