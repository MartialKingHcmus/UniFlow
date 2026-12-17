package vn.hcmus.uniflow.feature.learning.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentItem
import vn.hcmus.uniflow.feature.learning.domain.model.NoteLimits
import vn.hcmus.uniflow.feature.learning.ui.component.DocumentLinkChip
import vn.hcmus.uniflow.feature.learning.ui.component.MarkdownPreview
import vn.hcmus.uniflow.feature.learning.ui.component.MarkdownToolbar
import vn.hcmus.uniflow.feature.learning.ui.component.MockDataBanner
import vn.hcmus.uniflow.feature.learning.ui.component.SyncBadge
import vn.hcmus.uniflow.feature.learning.ui.component.UnsavedChangesDialog
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorEffect
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.NoteEditorUiState
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.NoteEditorViewModel

@Composable
fun NoteEditorRoute(
    container: LearningContainer,
    courseId: String,
    noteId: String,
    initialDocumentId: String?,
    onNavigateBack: () -> Unit,
    onOpenDocument: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: NoteEditorViewModel = viewModel(
        key = "note_editor_${container.ownerUid}_${courseId}_${noteId}_${initialDocumentId.orEmpty()}",
        factory = container.provideNoteEditorViewModelFactory(
            courseId = courseId,
            noteId = noteId,
            initialDocumentId = initialDocumentId,
        ),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val editingState = uiState as? NoteEditorUiState.Editing
    BackHandler(enabled = editingState?.isDirty == true) {
        viewModel.onEvent(NoteEditorUiEvent.AttemptNavigateBack)
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                NoteEditorEffect.NavigateBack -> onNavigateBack()
                is NoteEditorEffect.NavigateToDocumentViewer -> onOpenDocument(effect.documentId)
                is NoteEditorEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(
                        message = effect.message,
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    NoteEditorScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    uiState: NoteEditorUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (NoteEditorUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editing = uiState as? NoteEditorUiState.Editing

    if (editing?.showUnsavedDialog == true) {
        UnsavedChangesDialog(
            onSaveAndLeave = { onEvent(NoteEditorUiEvent.SaveAndNavigateBack) },
            onDiscardAndLeave = { onEvent(NoteEditorUiEvent.DiscardAndNavigateBack) },
            onStay = { onEvent(NoteEditorUiEvent.DismissUnsavedDialog) },
        )
    }

    if (editing?.showDocumentPicker == true) {
        DocumentLinkPickerDialog(
            documents = editing.availableDocuments,
            selectedDocumentId = editing.documentId,
            onSelect = { docId -> onEvent(NoteEditorUiEvent.SelectLinkedDocument(docId)) },
            onDismiss = { onEvent(NoteEditorUiEvent.DismissDocumentPicker) },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    TextButton(onClick = { onEvent(NoteEditorUiEvent.AttemptNavigateBack) }) {
                        Text(text = "←")
                    }
                },
                title = {
                    Text(
                        text = if (uiState.isNewNote) "Tạo ghi chú" else "Chỉnh sửa ghi chú",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (editing != null) {
                        TextButton(
                            onClick = { onEvent(NoteEditorUiEvent.SaveClicked) },
                            enabled = !editing.isSaving,
                        ) {
                            Text(text = if (editing.isSaving) "Đang lưu…" else "Lưu")
                        }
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

            when (uiState) {
                is NoteEditorUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is NoteEditorUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { onEvent(NoteEditorUiEvent.RetryLoad) }) {
                            Text(text = "Thử lại")
                        }
                    }
                }

                is NoteEditorUiState.Editing -> {
                    NoteEditorBody(
                        state = uiState,
                        onEvent = onEvent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteEditorBody(
    state: NoteEditorUiState.Editing,
    onEvent: (NoteEditorUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var contentFieldValue by remember(state.noteId) {
        mutableStateOf(
            TextFieldValue(
                text = state.content,
                selection = TextRange(
                    state.selection.start.coerceIn(0, state.content.length),
                    state.selection.end.coerceIn(0, state.content.length),
                ),
            )
        )
    }

    LaunchedEffect(state.content, state.selection) {
        val targetRange = TextRange(
            state.selection.start.coerceIn(0, state.content.length),
            state.selection.end.coerceIn(0, state.content.length),
        )
        if (contentFieldValue.text != state.content || contentFieldValue.selection != targetRange) {
            contentFieldValue = TextFieldValue(text = state.content, selection = targetRange)
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.inlineError?.let { errorMsg ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onEvent(NoteEditorUiEvent.SaveClicked) }) {
                        Text(text = "Thử lại")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !state.isPreviewMode,
                onClick = { onEvent(NoteEditorUiEvent.TogglePreview(false)) },
                label = { Text(text = "Soạn") },
            )
            FilterChip(
                selected = state.isPreviewMode,
                onClick = { onEvent(NoteEditorUiEvent.TogglePreview(true)) },
                label = { Text(text = "Xem trước") },
            )
            Spacer(modifier = Modifier.weight(1f))
            SyncBadge(syncState = state.syncState)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val docId = state.documentId
            if (!docId.isNullOrBlank()) {
                DocumentLinkChip(
                    label = state.linkedDocumentName ?: "Tài liệu không còn khả dụng",
                    isAvailable = state.isLinkedDocumentAvailable,
                    onClick = { onEvent(NoteEditorUiEvent.LinkedDocumentClicked) },
                    modifier = Modifier.weight(1f, fill = false),
                )
                TextButton(onClick = { onEvent(NoteEditorUiEvent.SelectLinkedDocument(null)) }) {
                    Text(text = "Bỏ gắn")
                }
            } else {
                OutlinedButton(onClick = { onEvent(NoteEditorUiEvent.OpenDocumentPicker) }) {
                    Text(text = "Gắn tài liệu")
                }
            }
            if (!docId.isNullOrBlank()) {
                TextButton(onClick = { onEvent(NoteEditorUiEvent.OpenDocumentPicker) }) {
                    Text(text = "Đổi")
                }
            }
        }

        if (state.isPreviewMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.title.isNotBlank()) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                MarkdownPreview(markdown = state.content)
            }
        } else {
            OutlinedTextField(
                value = state.title,
                onValueChange = { onEvent(NoteEditorUiEvent.TitleChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(text = "Tiêu đề (tối đa ${NoteLimits.MAX_TITLE_LENGTH} ký tự)") },
                placeholder = { Text(text = "Để trống sẽ tự lấy dòng đầu nội dung") },
            )

            MarkdownToolbar(
                onFormatClick = { format ->
                    onEvent(
                        NoteEditorUiEvent.FormatClicked(
                            format = format,
                            selectionStart = contentFieldValue.selection.start,
                            selectionEnd = contentFieldValue.selection.end,
                        )
                    )
                },
            )

            OutlinedTextField(
                value = contentFieldValue,
                onValueChange = { newValue ->
                    contentFieldValue = newValue
                    onEvent(
                        NoteEditorUiEvent.ContentChanged(
                            content = newValue.text,
                            selectionStart = newValue.selection.start,
                            selectionEnd = newValue.selection.end,
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 12.dp),
                label = { Text(text = "Nội dung Markdown") },
                placeholder = { Text(text = "Viết ghi chú bằng Markdown (#, **đậm**, - danh sách, ```code```)...") },
            )
        }
    }
}

@Composable
private fun DocumentLinkPickerDialog(
    documents: List<DocumentItem>,
    selectedDocumentId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Chọn tài liệu liên kết",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            if (documents.isEmpty()) {
                Text(
                    text = "Môn này chưa có tài liệu READY nào.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item(key = "none") {
                        TextButton(
                            onClick = { onSelect(null) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Không gắn tài liệu",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    items(
                        items = documents,
                        key = { it.documentId },
                    ) { doc ->
                        val isSelected = doc.documentId == selectedDocumentId
                        TextButton(
                            onClick = { onSelect(doc.documentId) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isSelected) "✓ ${doc.fileName}" else doc.fileName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Đóng")
            }
        },
    )
}
