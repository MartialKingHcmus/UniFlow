package vn.hcmus.uniflow.feature.learning.domain.usecase

import kotlin.math.roundToInt
import kotlin.math.sqrt
import vn.hcmus.uniflow.feature.learning.domain.model.RenderSize
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerLimits

fun computePageRenderSize(
    pageW: Int,
    pageH: Int,
    targetWidthPx: Int,
    maxPixels: Long = ViewerLimits.MAX_PDF_RENDER_PIXELS,
): RenderSize {
    val safePageW = pageW.coerceAtLeast(1)
    val safePageH = pageH.coerceAtLeast(1)
    val safeTargetW = targetWidthPx.coerceAtLeast(1)
    val safeMaxPixels = maxPixels.coerceAtLeast(1L)

    val aspectRatio = safePageH.toDouble() / safePageW.toDouble()
    var width = safeTargetW
    var height = (width * aspectRatio).roundToInt().coerceAtLeast(1)

    val totalPixels = width.toLong() * height.toLong()
    if (totalPixels > safeMaxPixels) {
        val scale = sqrt(safeMaxPixels.toDouble() / totalPixels.toDouble())
        width = (width * scale).toInt().coerceAtLeast(1)
        height = (height * scale).toInt().coerceAtLeast(1)
    }

    return RenderSize(widthPx = width, heightPx = height)
}
