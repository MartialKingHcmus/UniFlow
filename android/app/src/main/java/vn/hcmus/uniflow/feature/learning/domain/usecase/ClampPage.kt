package vn.hcmus.uniflow.feature.learning.domain.usecase

fun clampPage(
    page: Int,
    pageCount: Int,
): Int {
    if (pageCount <= 0) return 0
    return page.coerceIn(0, pageCount - 1)
}
