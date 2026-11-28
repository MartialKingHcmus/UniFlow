package vn.hcmus.uniflow.feature.learning.domain.model

object ViewerLimits {
    const val MAX_TEXT_PREVIEW_BYTES: Int = 1024 * 1024 // 1 MB
    const val MAX_PDF_RENDER_PIXELS: Long = 4_000_000L
    const val PDF_PAGE_CACHE_MAX_PAGES: Int = 5
    const val MIN_ZOOM: Float = 1f
    const val MAX_ZOOM: Float = 3f
    const val ZOOM_STEP: Float = 0.5f
}
