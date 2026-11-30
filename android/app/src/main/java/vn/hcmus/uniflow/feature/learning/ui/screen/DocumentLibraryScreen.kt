package vn.hcmus.uniflow.feature.learning.ui.screen

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.domain.model.DocumentLimits
import vn.hcmus.uniflow.feature.learning.ui.component.ConfirmDeleteDialog
import vn.hcmus.uniflow.feature.learning.ui.component.DocumentFilterBar
import vn.hcmus.uniflow.feature.learning.ui.component.DocumentRow
import vn.hcmus.uniflow.feature.learning.ui.component.DocumentShimmer
import vn.hcmus.uniflow.feature.learning.ui.component.MockDataBanner
import vn.hcmus.uniflow.feature.learning.ui.component.RenameDialog
import vn.hcmus.uniflow.feature.learning.ui.component.UploadProgressCard
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryEffect
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryEmptyReason
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentLibraryUiState
import vn.hcmus.uniflow.feature.learning.ui.state.SelectedUploadInput
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.DocumentLibraryViewModel

@Composable
fun DocumentLibraryRoute(
    courseId: String,
    onNavigateBack: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onOpenNotes: () -> Unit = {},
    onOpenStudyHub: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    remember(appContext) {
        LearningContainer.configureContext(appContext)
        true
    }
    val viewModel: DocumentLibraryViewModel = viewModel(
        key = "document_library_$courseId",
        factory = LearningContainer.provideDocumentLibraryViewModelFactory(courseId),
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val input = readSelectedUploadInput(appContext, uri)
            viewModel.onEvent(DocumentLibraryUiEvent.UploadSelected(input))
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is DocumentLibraryEffect.NavigateToDocumentViewer -> {
                    onOpenDocument(effect.documentId)
                }

                is DocumentLibraryEffect.ShowSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = effect.actionLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.retryDeleteDocumentId != null) {
                        viewModel.onEvent(
                            DocumentLibraryUiEvent.RetryDelete(effect.retryDeleteDocumentId)
                        )
                    }
                }
            }
        }
    }

    DocumentLibraryScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onOpenNotes = onOpenNotes,
        onOpenStudyHub = onOpenStudyHub,
        onLaunchUploadPicker = {
            openDocumentLauncher.launch(DocumentLimits.ALLOWED_MIME_TYPES.toTypedArray())
        },
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentLibraryScreen(
    uiState: DocumentLibraryUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onLaunchUploadPicker: () -> Unit,
    onEvent: (DocumentLibraryUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenNotes: () -> Unit = {},
    onOpenStudyHub: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard = {
        focusManager.clearFocus()
        keyboardController?.hide()
        Unit
    }

    uiState.pendingRenameDoc?.let { doc ->
        RenameDialog(
            document = doc,
            onConfirm = { newName ->
                onEvent(DocumentLibraryUiEvent.ConfirmRename(doc.documentId, newName))
            },
            onDismiss = { onEvent(DocumentLibraryUiEvent.DismissRenameDialog) },
        )
    }

    uiState.pendingDeleteDoc?.let { doc ->
        ConfirmDeleteDialog(
            document = doc,
            onConfirm = { onEvent(DocumentLibraryUiEvent.ConfirmDelete(doc.documentId)) },
            onDismiss = { onEvent(DocumentLibraryUiEvent.DismissDeleteDialog) },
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
                        text = uiState.courseTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    TextButton(
                        onClick = {
                            dismissKeyboard()
                            onOpenNotes()
                        },
                    ) {
                        Text(text = "Ghi chú")
                    }
                    TextButton(
                        onClick = {
                            dismissKeyboard()
                            onOpenStudyHub()
                        },
                    ) {
                        Text(text = "Ôn tập")
                    }
                    TextButton(
                        onClick = {
                            dismissKeyboard()
                            onLaunchUploadPicker()
                        },
                    ) {
                        Text(text = "Tải lên")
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

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { onEvent(DocumentLibraryUiEvent.SearchQueryChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { dismissKeyboard() }),
                placeholder = { Text(text = "Tìm theo tên tài liệu") },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        TextButton(onClick = { onEvent(DocumentLibraryUiEvent.ClearSearchAndFilter) }) {
                            Text(text = "Xóa")
                        }
                    }
                } else {
                    null
                },
            )

            DocumentFilterBar(
                selectedFilter = uiState.selectedFilter,
                selectedSort = uiState.selectedSort,
                onSelectFilter = { filter ->
                    dismissKeyboard()
                    onEvent(DocumentLibraryUiEvent.FilterSelected(filter))
                },
                onSelectSort = { sort ->
                    dismissKeyboard()
                    onEvent(DocumentLibraryUiEvent.SortSelected(sort))
                },
            )

            if (uiState.uploads.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.uploads.forEach { upload ->
                        UploadProgressCard(
                            item = upload,
                            onCancel = { onEvent(DocumentLibraryUiEvent.CancelUpload(upload.documentId)) },
                            onRetry = { onEvent(DocumentLibraryUiEvent.RetryUpload(upload.documentId)) },
                            onDismiss = { onEvent(DocumentLibraryUiEvent.DismissFailedUpload(upload.documentId)) },
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when (uiState) {
                    is DocumentLibraryUiState.Loading -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(count = 4) {
                                DocumentShimmer()
                            }
                        }
                    }

                    is DocumentLibraryUiState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = uiState.documents,
                                key = { it.documentId },
                            ) { document ->
                                DocumentRow(
                                    document = document,
                                    onClick = {
                                        dismissKeyboard()
                                        onEvent(DocumentLibraryUiEvent.DocumentClicked(document.documentId))
                                    },
                                    onRenameClick = {
                                        onEvent(DocumentLibraryUiEvent.RequestRename(document))
                                    },
                                    onDeleteClick = {
                                        onEvent(DocumentLibraryUiEvent.RequestDelete(document))
                                    },
                                )
                            }
                        }
                    }

                    is DocumentLibraryUiState.Empty -> {
                        EmptyDocumentsContent(
                            reason = uiState.reason,
                            onUploadClick = onLaunchUploadPicker,
                            onClearFilterClick = {
                                onEvent(DocumentLibraryUiEvent.ClearSearchAndFilter)
                            },
                        )
                    }

                    is DocumentLibraryUiState.Error -> {
                        ErrorDocumentsContent(
                            message = uiState.message,
                            onRetry = { onEvent(DocumentLibraryUiEvent.RetryLoad) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDocumentsContent(
    reason: DocumentLibraryEmptyReason,
    onUploadClick: () -> Unit,
    onClearFilterClick: () -> Unit,
) {
    val message = when (reason) {
        DocumentLibraryEmptyReason.NO_DOCUMENTS -> "Môn này chưa có tài liệu"
        DocumentLibraryEmptyReason.NO_FILTERED_RESULTS -> "Không có tài liệu phù hợp"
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
            DocumentLibraryEmptyReason.NO_DOCUMENTS -> {
                Button(onClick = onUploadClick) {
                    Text(text = "Tải lên")
                }
            }

            DocumentLibraryEmptyReason.NO_FILTERED_RESULTS -> {
                OutlinedButton(onClick = onClearFilterClick) {
                    Text(text = "Xóa bộ lọc")
                }
            }
        }
    }
}

@Composable
private fun ErrorDocumentsContent(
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

private fun readSelectedUploadInput(
    appContext: Context,
    uri: Uri,
): SelectedUploadInput {
    val resolver = appContext.contentResolver
    var fileName = ""
    var sizeBytes = -1L

    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                    fileName = cursor.getString(nameIndex).orEmpty()
                }
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex)
                }
            }
        }

    if (fileName.isBlank()) {
        fileName = uri.lastPathSegment?.substringAfterLast('/').orEmpty()
    }
    val mimeType = resolver.getType(uri).orEmpty()

    var headBytes: ByteArray? = null
    resolver.openInputStream(uri)?.use { stream ->
        val header = ByteArray(16)
        val readCount = stream.read(header)
        if (readCount > 0) {
            headBytes = header.copyOf(readCount)
        }
        if (sizeBytes <= 0L) {
            var total = readCount.coerceAtLeast(0).toLong()
            val buffer = ByteArray(8192)
            while (total <= DocumentLimits.MAX_FILE_SIZE_BYTES + 1L) {
                val chunk = stream.read(buffer)
                if (chunk < 0) break
                total += chunk
            }
            sizeBytes = total
        }
    }

    return SelectedUploadInput(
        fileName = fileName,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        headBytes = headBytes,
        openInputStream = { resolver.openInputStream(uri) },
    )
}
