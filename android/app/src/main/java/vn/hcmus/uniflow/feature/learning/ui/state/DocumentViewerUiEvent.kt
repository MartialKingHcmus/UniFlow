package vn.hcmus.uniflow.feature.learning.ui.state

sealed interface DocumentViewerUiEvent {
    data object Retry : DocumentViewerUiEvent

    data class PageChanged(val pageIndex: Int) : DocumentViewerUiEvent

    data class JumpToPage(val oneBasedPage: Int) : DocumentViewerUiEvent

    data object ZoomIn : DocumentViewerUiEvent

    data object ZoomOut : DocumentViewerUiEvent

    data class ZoomChanged(val scale: Float) : DocumentViewerUiEvent

    data object ResetZoom : DocumentViewerUiEvent

    data object OpenExternally : DocumentViewerUiEvent

    data object DismissActionMessage : DocumentViewerUiEvent

    data object ImageDecodeFailed : DocumentViewerUiEvent
}
