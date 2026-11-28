package vn.hcmus.uniflow.feature.learning.ui.state

import vn.hcmus.uniflow.feature.learning.domain.model.ViewerContent
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerLimits

sealed interface DocumentViewerUiState {
    val documentId: String
    val courseId: String
    val fileName: String
    val showMockBanner: Boolean
    val currentPage: Int
    val pageCount: Int
    val zoomScale: Float
    val actionMessage: String?

    data class Loading(
        override val documentId: String,
        override val courseId: String = "",
        override val fileName: String = "Đang tải tài liệu...",
        override val showMockBanner: Boolean = false,
        override val currentPage: Int = 0,
        override val pageCount: Int = 0,
        override val zoomScale: Float = ViewerLimits.MIN_ZOOM,
        override val actionMessage: String? = null,
    ) : DocumentViewerUiState

    data class Success(
        override val documentId: String,
        override val courseId: String = "",
        override val fileName: String,
        override val showMockBanner: Boolean,
        override val currentPage: Int,
        override val pageCount: Int,
        override val zoomScale: Float,
        override val actionMessage: String? = null,
        val content: ViewerContent,
    ) : DocumentViewerUiState

    data class Empty(
        override val documentId: String,
        override val courseId: String = "",
        override val fileName: String,
        override val showMockBanner: Boolean,
        override val currentPage: Int = 0,
        override val pageCount: Int = 0,
        override val zoomScale: Float = ViewerLimits.MIN_ZOOM,
        override val actionMessage: String? = null,
        val message: String,
    ) : DocumentViewerUiState

    data class Error(
        override val documentId: String,
        override val courseId: String = "",
        override val fileName: String,
        override val showMockBanner: Boolean,
        override val currentPage: Int = 0,
        override val pageCount: Int = 0,
        override val zoomScale: Float = ViewerLimits.MIN_ZOOM,
        override val actionMessage: String? = null,
        val reason: ViewerFailureReason,
        val message: String,
    ) : DocumentViewerUiState
}
