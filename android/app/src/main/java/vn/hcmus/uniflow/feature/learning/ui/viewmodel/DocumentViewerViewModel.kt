package vn.hcmus.uniflow.feature.learning.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerContent
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerException
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerLimits
import vn.hcmus.uniflow.feature.learning.domain.repository.ExternalDocumentOpener
import vn.hcmus.uniflow.feature.learning.domain.repository.ExternalOpenResult
import vn.hcmus.uniflow.feature.learning.domain.repository.PdfPageSource
import vn.hcmus.uniflow.feature.learning.domain.repository.PdfPageSourceFactory
import vn.hcmus.uniflow.feature.learning.domain.usecase.PageBitmapCache
import vn.hcmus.uniflow.feature.learning.domain.usecase.PrepareDocumentForViewingUseCase
import vn.hcmus.uniflow.feature.learning.domain.usecase.clampPage
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentViewerUiEvent
import vn.hcmus.uniflow.feature.learning.ui.state.DocumentViewerUiState

open class BaseDocumentViewerViewModel<B : Any>(
    private val documentId: String,
    private val prepareDocumentForViewingUseCase: PrepareDocumentForViewingUseCase,
    private val pdfPageSourceFactory: PdfPageSourceFactory<B>,
    private val externalDocumentOpener: ExternalDocumentOpener,
    private val savedStateHandle: SavedStateHandle? = null,
    private val showMockBanner: Boolean = false,
    maxCachedPages: Int = ViewerLimits.PDF_PAGE_CACHE_MAX_PAGES,
    onEvictBitmap: (Int, B) -> Unit = { _, _ -> },
    externalScope: CoroutineScope? = null,
    private val sourceVersionId: String? = null,
    initialPage: Int = 1,
) : ViewModel() {

    private val scope: CoroutineScope = externalScope ?: viewModelScope

    private data class PageKey(val generation: Long, val index: Int, val widthPx: Int)

    private val pageCache = PageBitmapCache<PageKey, B>(
        maxEntries = maxCachedPages,
        onEvict = { key, bitmap -> onEvictBitmap(key.index, bitmap) },
    )
    private var pdfPageSource: PdfPageSource<B>? = null
    private var loadJob: Job? = null
    private var generation = 0L

    private var currentPageIndex = (initialPage.coerceAtLeast(1) - 1)
    private var savedPage: Int
        get() = savedStateHandle?.get<Int>(KEY_CURRENT_PAGE) ?: currentPageIndex
        set(value) {
            currentPageIndex = value
            savedStateHandle?.set(KEY_CURRENT_PAGE, value)
        }

    private var savedZoom: Float
        get() = savedStateHandle?.get<Float>(KEY_ZOOM_SCALE) ?: ViewerLimits.MIN_ZOOM
        set(value) {
            savedStateHandle?.set(KEY_ZOOM_SCALE, value)
        }

    private val _uiState = MutableStateFlow<DocumentViewerUiState>(
        DocumentViewerUiState.Loading(
            documentId = documentId,
            showMockBanner = showMockBanner,
            currentPage = savedPage,
            zoomScale = clampZoom(savedZoom),
        )
    )
    val uiState: StateFlow<DocumentViewerUiState> = _uiState.asStateFlow()

    private val _scrollToPageRequests = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val scrollToPageRequests: SharedFlow<Int> = _scrollToPageRequests.asSharedFlow()

    init {
        loadDocument()
    }

    fun onEvent(event: DocumentViewerUiEvent) {
        when (event) {
            DocumentViewerUiEvent.Retry -> loadDocument()
            is DocumentViewerUiEvent.PageChanged -> updateCurrentPage(event.pageIndex, emitScroll = false)
            is DocumentViewerUiEvent.JumpToPage -> updateCurrentPage(event.oneBasedPage - 1, emitScroll = true)
            DocumentViewerUiEvent.ZoomIn -> updateZoom(savedZoom + ViewerLimits.ZOOM_STEP)
            DocumentViewerUiEvent.ZoomOut -> updateZoom(savedZoom - ViewerLimits.ZOOM_STEP)
            is DocumentViewerUiEvent.ZoomChanged -> updateZoom(event.scale)
            DocumentViewerUiEvent.ResetZoom -> updateZoom(ViewerLimits.MIN_ZOOM)
            DocumentViewerUiEvent.OpenExternally -> handleOpenExternally()
            DocumentViewerUiEvent.DismissActionMessage -> updateActionMessage(null)
            DocumentViewerUiEvent.ImageDecodeFailed -> handleImageDecodeFailed()
        }
    }

    suspend fun renderPdfPage(
        pageIndex: Int,
        targetWidthPx: Int,
    ): Result<B> {
        val key = PageKey(generation, pageIndex, targetWidthPx)
        val source = pdfPageSource ?: return Result.failure(pdfUnavailable())
        pageCache.get(key)?.let { return Result.success(it) }

        val result = source.renderPage(pageIndex, targetWidthPx)
        currentCoroutineContext().ensureActive()
        if (key.generation != generation || pdfPageSource !== source) {
            return Result.failure(pdfUnavailable())
        }
        return result.onSuccess { pageCache.put(key, it) }
    }

    internal fun cachedPageCount(): Int = pageCache.size()

    private fun pdfUnavailable(): ViewerException =
        ViewerException(ViewerFailureReason.UNAVAILABLE, "Nguồn PDF chưa sẵn sàng.")

    internal fun closeResources() {
        generation += 1
        loadJob?.cancel()
        val source = pdfPageSource
        pdfPageSource = null
        pageCache.evictAll()
        source?.close()
    }

    override fun onCleared() {
        closeResources()
        super.onCleared()
    }

    private fun loadDocument() {
        closeResources()
        val loadGeneration = generation

        _uiState.value = DocumentViewerUiState.Loading(
            documentId = documentId,
            showMockBanner = showMockBanner,
            currentPage = savedPage,
            zoomScale = clampZoom(savedZoom),
        )

        loadJob = scope.launch {
            val result = prepareDocumentForViewingUseCase(documentId, sourceVersionId)
            if (loadGeneration != generation) return@launch
            val prepared = result.getOrElse { error ->
                if (error is CancellationException) throw error
                val viewerError = error as? ViewerException
                _uiState.value = DocumentViewerUiState.Error(
                    documentId = documentId,
                    fileName = "Không thể mở tài liệu",
                    showMockBanner = showMockBanner,
                    reason = viewerError?.reason ?: ViewerFailureReason.UNKNOWN,
                    message = viewerError?.message ?: "Đã có lỗi xảy ra khi mở tài liệu.",
                )
                return@launch
            }

            val fileName = prepared.document.fileName
            when (val content = prepared.content) {
                is ViewerContent.Pdf -> {
                    if (content.pageCount <= 0) {
                        _uiState.value = DocumentViewerUiState.Empty(
                            documentId = documentId,
                            fileName = fileName,
                            showMockBanner = showMockBanner,
                            message = "Tài liệu PDF không có trang nào.",
                        )
                        return@launch
                    }

                    val sourceResult = try {
                        pdfPageSourceFactory.open(content.file)
                    } catch (error: IOException) {
                        Result.failure(error)
                    }
                    if (loadGeneration != generation || !isActive) {
                        sourceResult.getOrNull()?.close()
                        return@launch
                    }
                    val source = sourceResult.getOrElse { error ->
                        if (error is CancellationException) throw error
                        val viewerError = error as? ViewerException
                        _uiState.value = DocumentViewerUiState.Error(
                            documentId = documentId,
                            fileName = fileName,
                            showMockBanner = showMockBanner,
                            reason = viewerError?.reason ?: ViewerFailureReason.UNAVAILABLE,
                            message = viewerError?.message ?: "Không thể mở tệp PDF.",
                        )
                        return@launch
                    }

                    if (source.pageCount <= 0) {
                        source.close()
                        _uiState.value = DocumentViewerUiState.Empty(
                            documentId = documentId,
                            fileName = fileName,
                            showMockBanner = showMockBanner,
                            message = "Tài liệu PDF không có trang nào.",
                        )
                        return@launch
                    }

                    if (sourceVersionId != null && savedPage >= source.pageCount) {
                        source.close()
                        _uiState.value = DocumentViewerUiState.Error(
                            documentId = documentId,
                            fileName = fileName,
                            showMockBanner = showMockBanner,
                            reason = ViewerFailureReason.NOT_FOUND,
                            message = "Trang ghi chú không có trong phiên bản tài liệu này.",
                        )
                        return@launch
                    }
                    pdfPageSource = source
                    val restoredPage = clampPage(savedPage, source.pageCount)
                    savedPage = restoredPage
                    val restoredZoom = clampZoom(savedZoom)
                    savedZoom = restoredZoom

                    _uiState.value = DocumentViewerUiState.Success(
                        documentId = documentId,
                        fileName = fileName,
                        showMockBanner = showMockBanner,
                        currentPage = restoredPage,
                        pageCount = source.pageCount,
                        zoomScale = restoredZoom,
                        content = content.copy(pageCount = source.pageCount),
                        renderGeneration = loadGeneration,
                        sourceVersionId = prepared.document.sourceVersionId,
                        courseId = prepared.document.courseId,
                    )
                    if (restoredPage > 0) {
                        _scrollToPageRequests.tryEmit(restoredPage)
                    }
                }

                is ViewerContent.Image -> {
                    if (content.file.length() <= 0L) {
                        _uiState.value = DocumentViewerUiState.Empty(
                            documentId = documentId,
                            fileName = fileName,
                            showMockBanner = showMockBanner,
                            message = "Tệp ảnh rỗng (0 byte).",
                        )
                    } else {
                        val restoredZoom = clampZoom(savedZoom)
                        savedZoom = restoredZoom
                        _uiState.value = DocumentViewerUiState.Success(
                            documentId = documentId,
                            fileName = fileName,
                            showMockBanner = showMockBanner,
                            currentPage = 0,
                            pageCount = 0,
                            zoomScale = restoredZoom,
                            content = content,
                        )
                    }
                }

                is ViewerContent.Text -> {
                    if (content.content.isEmpty()) {
                        _uiState.value = DocumentViewerUiState.Empty(
                            documentId = documentId,
                            fileName = fileName,
                            showMockBanner = showMockBanner,
                            message = "Tệp văn bản trống (0 byte).",
                        )
                    } else {
                        _uiState.value = DocumentViewerUiState.Success(
                            documentId = documentId,
                            fileName = fileName,
                            showMockBanner = showMockBanner,
                            currentPage = 0,
                            pageCount = 0,
                            zoomScale = ViewerLimits.MIN_ZOOM,
                            content = content,
                        )
                    }
                }

                is ViewerContent.External -> {
                    _uiState.value = DocumentViewerUiState.Success(
                        documentId = documentId,
                        fileName = fileName,
                        showMockBanner = showMockBanner,
                        currentPage = 0,
                        pageCount = 0,
                        zoomScale = ViewerLimits.MIN_ZOOM,
                        content = content,
                    )
                }
            }
        }
    }

    private fun updateCurrentPage(pageIndex: Int, emitScroll: Boolean) {
        val current = _uiState.value as? DocumentViewerUiState.Success ?: return
        if (current.pageCount <= 0) return
        val clamped = clampPage(pageIndex, current.pageCount)
        savedPage = clamped
        _uiState.value = current.copy(currentPage = clamped)
        if (emitScroll) {
            _scrollToPageRequests.tryEmit(clamped)
        }
    }

    private fun updateZoom(scale: Float) {
        val clamped = clampZoom(scale)
        savedZoom = clamped
        _uiState.value = when (val current = _uiState.value) {
            is DocumentViewerUiState.Loading -> current.copy(zoomScale = clamped)
            is DocumentViewerUiState.Success -> current.copy(zoomScale = clamped)
            is DocumentViewerUiState.Empty -> current.copy(zoomScale = clamped)
            is DocumentViewerUiState.Error -> current.copy(zoomScale = clamped)
        }
    }

    private fun handleOpenExternally() {
        val current = _uiState.value as? DocumentViewerUiState.Success ?: return
        val external = current.content as? ViewerContent.External ?: return
        when (val result = externalDocumentOpener.open(external.file, external.mimeType, external.fileName)) {
            ExternalOpenResult.Opened -> Unit
            is ExternalOpenResult.Failed -> updateActionMessage(result.message)
        }
    }

    private fun handleImageDecodeFailed() {
        val current = _uiState.value
        _uiState.value = DocumentViewerUiState.Error(
            documentId = current.documentId,
            fileName = current.fileName,
            showMockBanner = current.showMockBanner,
            reason = ViewerFailureReason.IMAGE_DECODE_FAILED,
            message = "Không thể giải mã tệp ảnh này.",
        )
    }

    private fun updateActionMessage(message: String?) {
        _uiState.value = when (val current = _uiState.value) {
            is DocumentViewerUiState.Loading -> current.copy(actionMessage = message)
            is DocumentViewerUiState.Success -> current.copy(actionMessage = message)
            is DocumentViewerUiState.Empty -> current.copy(actionMessage = message)
            is DocumentViewerUiState.Error -> current.copy(actionMessage = message)
        }
    }

    private fun clampZoom(scale: Float): Float {
        return scale.coerceIn(ViewerLimits.MIN_ZOOM, ViewerLimits.MAX_ZOOM)
    }

    companion object {
        private const val KEY_CURRENT_PAGE = "viewer_current_page"
        private const val KEY_ZOOM_SCALE = "viewer_zoom_scale"
    }
}

class DocumentViewerViewModel(
    documentId: String,
    prepareDocumentForViewingUseCase: PrepareDocumentForViewingUseCase,
    pdfPageSourceFactory: PdfPageSourceFactory<Bitmap>,
    externalDocumentOpener: ExternalDocumentOpener,
    savedStateHandle: SavedStateHandle? = null,
    showMockBanner: Boolean = false,
    sourceVersionId: String? = null,
    initialPage: Int = 1,
) : BaseDocumentViewerViewModel<Bitmap>(
    documentId = documentId,
    prepareDocumentForViewingUseCase = prepareDocumentForViewingUseCase,
    pdfPageSourceFactory = pdfPageSourceFactory,
    externalDocumentOpener = externalDocumentOpener,
    savedStateHandle = savedStateHandle,
    showMockBanner = showMockBanner,
    sourceVersionId = sourceVersionId,
    initialPage = initialPage,
)
