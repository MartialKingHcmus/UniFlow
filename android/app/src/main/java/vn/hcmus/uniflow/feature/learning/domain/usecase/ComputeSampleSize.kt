package vn.hcmus.uniflow.feature.learning.domain.usecase

fun computeSampleSize(
    srcW: Int,
    srcH: Int,
    reqW: Int,
    reqH: Int,
): Int {
    if (srcW <= 0 || srcH <= 0 || reqW <= 0 || reqH <= 0) return 1
    var inSampleSize = 1
    if (srcH > reqH || srcW > reqW) {
        val halfHeight = srcH / 2
        val halfWidth = srcW / 2
        while (halfHeight / inSampleSize >= reqH && halfWidth / inSampleSize >= reqW) {
            inSampleSize *= 2
        }
    }
    return inSampleSize.coerceAtLeast(1)
}
