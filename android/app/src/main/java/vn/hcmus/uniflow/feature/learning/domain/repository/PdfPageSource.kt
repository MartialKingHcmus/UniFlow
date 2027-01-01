package vn.hcmus.uniflow.feature.learning.domain.repository

import java.io.File

interface PdfPageSource<B : Any> : AutoCloseable {
    val pageCount: Int

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Result<B>

    override fun close()
}

interface PdfPageSourceFactory<B : Any> {
    suspend fun open(file: File): Result<PdfPageSource<B>>
}
