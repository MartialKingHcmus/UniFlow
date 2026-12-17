package vn.hcmus.uniflow.feature.learning.ui.screen

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.ui.component.ConfirmDeleteNoteDialog
import vn.hcmus.uniflow.feature.learning.ui.component.DocumentShimmer
import vn.hcmus.uniflow.feature.learning.ui.component.MockDataBanner
import vn.hcmus.uniflow.feature.learning.ui.component.NoteCard
import vn.hcmus.uniflow.feature.learning.ui.component.NoteFilterBar
import vn.hcmus.uniflow.feature.learning.ui.component.OfflineInfoBar
import vn.hcmus.uniflow.feature.learning.ui.state.NotesEffect
import vn.hcmus.uniflow.feature.learning.ui.state.NotesEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.NotesUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.NotesUiState
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.NotesViewModel

@Composable
fun NotesRoute(
    container: LearningContainer,
    courseId: String,
    onNavigateBack: () -> Unit,
    onOpenNoteEditor: (noteId: String) -> Unit,
    onOpenDocument: (documentId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: NotesViewModel = viewModel(
        key = "notes_${container.ownerUid}_$courseId",
        factory = container.provideNotesViewModelFactory(courseId),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NotesEffect.NavigateToNoteEditor -> onOpenNoteEditor(effect.noteId)
                is NotesEffect.NavigateToDocumentViewer -> onOpenDocument(effect.documentId)
                is NotesEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(
                        message = effect.message,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    NotesScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    uiState: NotesUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onEvent: (NotesUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard = {
        focusManager.clearFocus()
        keyboardController?.hide()
        Unit
    }

    uiState.pendingDeleteNote?.let { note ->
        ConfirmDeleteNoteDialog(
            note = note,
            onConfirm = { onEvent(NotesUiEvent.ConfirmDelete(note.noteId)) },
            onDismiss = { onEvent(NotesUiEvent.DismissDeleteDialog) },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { dismissKeyboard() })
            },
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
                        text = "Ghi chú · ${uiState.courseTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    TextButton(
                        onClick = {
                            dismissKeyboard()
                            onEvent(NotesUiEvent.CreateNoteClicked)
                        },
                    ) {
                        Text(text = "+ Tạo")
                    }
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

            OfflineInfoBar(
                isOffline = uiState.isOffline,
                pendingSyncCount = uiState.pendingSyncCount,
                onSyncNow = { onEvent(NotesUiEvent.SyncNow) },
            )

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { onEvent(NotesUiEvent.SearchQueryChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { dismissKeyboard() }),
                placeholder = { Text(text = "Tìm theo tiêu đề hoặc nội dung") },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        TextButton(onClick = { onEvent(NotesUiEvent.ClearSearchAndFilter) }) {
                            Text(text = "Xóa")
                        }
                    }
                } else {
                    null
                },
            )

            val readyDocs = when (uiState) {
                is NotesUiState.Success -> uiState.readyDocuments
                is NotesUiState.Empty -> uiState.readyDocuments
                else -> emptyList()
            }
            if (readyDocs.isNotEmpty() || uiState is NotesUiState.Success) {
                NoteFilterBar(
                    selectedFilter = uiState.selectedFilter,
                    readyDocuments = readyDocs,
                    onSelectFilter = { filter ->
                        dismissKeyboard()
                        onEvent(NotesUiEvent.FilterSelected(filter))
                    },
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when (uiState) {
                    is NotesUiState.Loading -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(count = 3) {
                                DocumentShimmer()
                            }
                        }
                    }

                    is NotesUiState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = uiState.notes,
                                key = { it.noteId },
                            ) { note ->
                                val linkedName = note.documentId?.let { uiState.documentTitlesById[it] }
                                NoteCard(
                                    note = note,
                                    linkedDocumentName = linkedName,
                                    onClick = {
                                        dismissKeyboard()
                                        onEvent(NotesUiEvent.NoteClicked(note.noteId))
                                    },
                                    onDocumentChipClick = { docId ->
                                        dismissKeyboard()
                                        onEvent(NotesUiEvent.DocumentChipClicked(docId))
                                    },
                                    onDeleteClick = {
                                        onEvent(NotesUiEvent.RequestDelete(note))
                                    },
                                )
                            }
                        }
                    }

                    is NotesUiState.Empty -> {
                        EmptyNotesContent(
                            reason = uiState.reason,
                            onCreateClick = { onEvent(NotesUiEvent.CreateNoteClicked) },
                            onClearFilterClick = { onEvent(NotesUiEvent.ClearSearchAndFilter) },
                        )
                    }

                    is NotesUiState.Error -> {
                        ErrorNotesContent(
                            message = uiState.message,
                            onRetry = { onEvent(NotesUiEvent.RetryLoad) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNotesContent(
    reason: NotesEmptyReason,
    onCreateClick: () -> Unit,
    onClearFilterClick: () -> Unit,
) {
    val message = when (reason) {
        NotesEmptyReason.NO_NOTES -> "Chưa có ghi chú nào"
        NotesEmptyReason.NO_FILTERED_RESULTS -> "Không có ghi chú phù hợp"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(14.dp))
        when (reason) {
            NotesEmptyReason.NO_NOTES -> {
                Button(onClick = onCreateClick) {
                    Text(text = "Tạo ghi chú")
                }
            }

            NotesEmptyReason.NO_FILTERED_RESULTS -> {
                OutlinedButton(onClick = onClearFilterClick) {
                    Text(text = "Xóa bộ lọc")
                }
            }
        }
    }
}

@Composable
private fun ErrorNotesContent(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(text = "Thử lại")
        }
    }
}
