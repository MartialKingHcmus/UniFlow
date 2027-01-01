package vn.hcmus.uniflow.feature.learning.ui.screen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.feature.learning.domain.model.NoteSource
import vn.hcmus.uniflow.feature.learning.di.LearningContainer
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerContent
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerLimits
import vn.hcmus.uniflow.feature.learning.domain.usecase.computeSampleSize
import vn.hcmus.uniflow.feature.learning.domain.usecase.formatFileSize
import vn.hcmus.uniflow.feature.learning.ui.component.MockDataBanner
import vn.hcmus.uniflow.feature.learning.ui.component.PageIndicator
import vn.hcmus.uniflow.feature.learning.ui.component.ViewerErrorState
import vn.hcmus.uniflow.feature.learning.ui.component.ZoomControls
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentViewerUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentViewerUiState
import vn.hcmus.uniflow.feature.learning.ui.viewmodel.DocumentViewerViewModel

@Composable
fun DocumentViewerRoute(
    container: LearningContainer,
    documentId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    sourceVersionId: String? = null,
    initialPage: Int = 1,
    onCreateNote: ((String, NoteSource) -> Unit)? = null,
    viewModel: DocumentViewerViewModel = viewModel(
        key = "document_viewer:${container.ownerUid}:$documentId",
        factory = container.provideDocumentViewerViewModelFactory(documentId, sourceVersionId, initialPage),
    ),
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.actionMessage) {
        val msg = uiState.actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        viewModel.onEvent(DocumentViewerUiEvent.DismissActionMessage)
    }

    DocumentViewerScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        scrollToPageRequests = viewModel.scrollToPageRequests,
        renderPdfPage = viewModel::renderPdfPage,
        onCreateNote = onCreateNote,
        onNavigateBack = onNavigateBack,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentViewerScreen(
    uiState: DocumentViewerUiState,
    snackbarHostState: SnackbarHostState,
    scrollToPageRequests: SharedFlow<Int>?,
    renderPdfPage: suspend (Int, Int) -> Result<Bitmap>,
    onNavigateBack: () -> Unit,
    onEvent: (DocumentViewerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    onCreateNote: ((String, NoteSource) -> Unit)? = null,
) {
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
                actions = {
                    val ready = uiState as? DocumentViewerUiState.Success
                    val version = ready?.sourceVersionId
                    if (onCreateNote != null && ready != null && version != null &&
                        ready.courseId.isNotBlank() && ready.content is ViewerContent.Pdf) {
                        TextButton(onClick = {
                            onCreateNote(ready.courseId, NoteSource(ready.documentId, version, ready.currentPage + 1))
                        }) { Text("Ghi chú") }
                    }
                },
                title = {
                    Text(
                        text = uiState.fileName,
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
                .padding(innerPadding),
        ) {
            if (uiState.showMockBanner) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    MockDataBanner()
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when (uiState) {
                    is DocumentViewerUiState.Loading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Đang chuẩn bị tài liệu...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is DocumentViewerUiState.Empty -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    is DocumentViewerUiState.Error -> {
                        ViewerErrorState(
                            message = uiState.message,
                            onRetry = { onEvent(DocumentViewerUiEvent.Retry) },
                        )
                    }

                    is DocumentViewerUiState.Success -> {
                        when (val content = uiState.content) {
                            is ViewerContent.Pdf -> {
                                key(uiState.renderGeneration) {
                                    PdfViewerContent(
                                        pageCount = uiState.pageCount,
                                        currentPage = uiState.currentPage,
                                        zoomScale = uiState.zoomScale,
                                        scrollToPageRequests = scrollToPageRequests,
                                        renderPdfPage = renderPdfPage,
                                        onEvent = onEvent,
                                    )
                                }
                            }

                            is ViewerContent.Image -> {
                                ImageViewerContent(
                                    file = content.file,
                                    fileName = uiState.fileName,
                                    zoomScale = uiState.zoomScale,
                                    onEvent = onEvent,
                                )
                            }

                            is ViewerContent.Text -> {
                                TextViewerContent(
                                    content = content.content,
                                    truncated = content.truncated,
                                )
                            }

                            is ViewerContent.External -> {
                                ExternalDocumentContent(
                                    content = content,
                                    onOpenExternally = { onEvent(DocumentViewerUiEvent.OpenExternally) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfViewerContent(
    pageCount: Int,
    currentPage: Int,
    zoomScale: Float,
    scrollToPageRequests: SharedFlow<Int>?,
    renderPdfPage: suspend (Int, Int) -> Result<Bitmap>,
    onEvent: (DocumentViewerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentPage)
    val horizontalScrollState = rememberScrollState()

    LaunchedEffect(scrollToPageRequests) {
        scrollToPageRequests?.collect { targetIndex ->
            listState.scrollToItem(targetIndex)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { visibleIndex ->
                onEvent(DocumentViewerUiEvent.PageChanged(visibleIndex))
            }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageIndicator(
                    currentPageZeroBased = currentPage,
                    pageCount = pageCount,
                    onJumpToPage = { oneBased -> onEvent(DocumentViewerUiEvent.JumpToPage(oneBased)) },
                )
                ZoomControls(
                    zoomScale = zoomScale,
                    onZoomOut = { onEvent(DocumentViewerUiEvent.ZoomOut) },
                    onZoomIn = { onEvent(DocumentViewerUiEvent.ZoomIn) },
                    onResetZoom = { onEvent(DocumentViewerUiEvent.ResetZoom) },
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .detectPinchZoom(
                    currentZoom = zoomScale,
                    onZoomChange = { nextZoom ->
                        onEvent(DocumentViewerUiEvent.ZoomChanged(nextZoom))
                    },
                ),
        ) {
            val viewportWidthPx = constraints.maxWidth.coerceAtLeast(1)
            val renderWidthPx = (viewportWidthPx * zoomScale).toInt().coerceAtLeast(viewportWidthPx)
            val zoomedWidthDp = maxWidth * zoomScale
            val pagePadding = 12.dp
            val lastPageMinHeight = (maxHeight - pagePadding * 2).coerceAtLeast(0.dp)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (zoomScale > ViewerLimits.MIN_ZOOM) {
                            Modifier.horizontalScroll(horizontalScrollState)
                        } else {
                            Modifier
                        }
                    ),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .then(
                            if (zoomScale > ViewerLimits.MIN_ZOOM) {
                                Modifier.height(this@BoxWithConstraints.maxHeight)
                            } else {
                                Modifier.fillMaxSize()
                            }
                        )
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(vertical = pagePadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        count = pageCount,
                        key = { it },
                    ) { pageIndex ->
                        // Preserve room to align even a short final page with the top of the viewer.
                        Box(Modifier.heightIn(min = if (pageIndex == pageCount - 1) lastPageMinHeight else 0.dp)) {
                            PdfPageCard(
                                pageIndex = pageIndex,
                                renderWidthPx = renderWidthPx,
                                cardWidth = zoomedWidthDp - 24.dp,
                                renderPdfPage = renderPdfPage,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    pageIndex: Int,
    renderWidthPx: Int,
    cardWidth: androidx.compose.ui.unit.Dp,
    renderPdfPage: suspend (Int, Int) -> Result<Bitmap>,
) {
    var pageBitmap by remember(pageIndex, renderWidthPx) { mutableStateOf<Bitmap?>(null) }
    var pageError by remember(pageIndex, renderWidthPx) { mutableStateOf<String?>(null) }

    LaunchedEffect(pageIndex, renderWidthPx) {
        pageError = null
        renderPdfPage(pageIndex, renderWidthPx)
            .onSuccess { bmp -> pageBitmap = bmp }
            .onFailure { err -> pageError = err.message ?: "Không hiển thị được trang ${pageIndex + 1}." }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        val bmp = pageBitmap
        if (bmp != null) {
            val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.4f, 2.5f)
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Trang ${pageIndex + 1}",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (pageError != null) {
                    Text(
                        text = pageError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Đang render trang ${pageIndex + 1}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImageViewerContent(
    file: File,
    fileName: String,
    zoomScale: Float,
    onEvent: (DocumentViewerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var decodedBitmap by remember(file.absolutePath) { mutableStateOf<Bitmap?>(null) }
    var isDecoding by remember(file.absolutePath) { mutableStateOf(true) }
    var panOffset by remember(file.absolutePath) { mutableStateOf(Offset.Zero) }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ZoomControls(
                    zoomScale = zoomScale,
                    onZoomOut = {
                        panOffset = Offset.Zero
                        onEvent(DocumentViewerUiEvent.ZoomOut)
                    },
                    onZoomIn = { onEvent(DocumentViewerUiEvent.ZoomIn) },
                    onResetZoom = {
                        panOffset = Offset.Zero
                        onEvent(DocumentViewerUiEvent.ResetZoom)
                    },
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (zoomScale * zoom).coerceIn(ViewerLimits.MIN_ZOOM, ViewerLimits.MAX_ZOOM)
                        onEvent(DocumentViewerUiEvent.ZoomChanged(nextScale))
                        if (nextScale > ViewerLimits.MIN_ZOOM) {
                            panOffset += pan
                        } else {
                            panOffset = Offset.Zero
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val reqW = constraints.maxWidth.coerceAtLeast(1)
            val reqH = constraints.maxHeight.coerceAtLeast(1)

            LaunchedEffect(file.absolutePath, reqW, reqH) {
                isDecoding = true
                val bitmap = withContext(Dispatchers.IO) {
                    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                        null
                    } else {
                        val decodeOpts = BitmapFactory.Options().apply {
                            inSampleSize = computeSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, reqW, reqH)
                        }
                        BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                    }
                }
                isDecoding = false
                if (bitmap == null) {
                    onEvent(DocumentViewerUiEvent.ImageDecodeFailed)
                } else {
                    decodedBitmap = bitmap
                }
            }

            val bmp = decodedBitmap
            if (isDecoding && bmp == null) {
                CircularProgressIndicator()
            } else if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = fileName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                )
            }
        }
    }
}

@Composable
fun TextViewerContent(
    content: String,
    truncated: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (truncated) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Đã rút gọn (vượt quá giới hạn xem trước ${formatFileSize(ViewerLimits.MAX_TEXT_PREVIEW_BYTES.toLong())})",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        SelectionContainer {
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun ExternalDocumentContent(
    content: ViewerContent.External,
    onOpenExternally: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = content.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Loại tệp: ${content.mimeType.ifBlank { "Không xác định" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Dung lượng: ${formatFileSize(content.file.length())}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onOpenExternally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "Mở bằng ứng dụng ngoài")
                }
            }
        }
    }
}

private fun Modifier.detectPinchZoom(
    currentZoom: Float,
    onZoomChange: (Float) -> Unit,
): Modifier = pointerInput(currentZoom) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var zoom = currentZoom
        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2) {
                val zoomChange = event.calculateZoom()
                if (zoomChange != 1f) {
                    zoom = (zoom * zoomChange).coerceIn(ViewerLimits.MIN_ZOOM, ViewerLimits.MAX_ZOOM)
                    onZoomChange(zoom)
                    event.changes.forEach { it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}
