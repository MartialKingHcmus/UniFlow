package vn.hcmus.uniflow.feature.learning.data.datasource.local

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerException
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerFailureReason
import vn.hcmus.uniflow.feature.learning.domain.repository.PdfPageSource
import vn.hcmus.uniflow.feature.learning.domain.repository.PdfPageSourceFactory
import vn.hcmus.uniflow.feature.learning.domain.usecase.computePageRenderSize

class AndroidPdfPageSource(
    private val pdfRenderer: PdfRenderer,
) : PdfPageSource<Bitmap> {

    private val renderMutex = Mutex()
    private val lifecycle = Any()
    private var closeRequested = false
    private var rendering = false

    override val pageCount: Int = pdfRenderer.pageCount

    override suspend fun renderPage(
        pageIndex: Int,
        targetWidthPx: Int,
    ): Result<Bitmap> = renderMutex.withLock {
        if (pageIndex !in 0 until pageCount) {
            return@withLock Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.CORRUPT_PDF,
                    message = "Số trang PDF không hợp lệ (${pageIndex + 1}/$pageCount).",
                )
            )
        }

        withContext(Dispatchers.IO) {
            synchronized(lifecycle) {
                if (closeRequested) {
                    return@withContext Result.failure(
                        ViewerException(ViewerFailureReason.UNAVAILABLE, "Trình đọc PDF đã đóng.")
                    )
                }
                rendering = true
            }

            try {
                val bitmap = pdfRenderer.openPage(pageIndex).use { page ->
                    val renderSize = computePageRenderSize(page.width, page.height, targetWidthPx)
                    val image = Bitmap.createBitmap(renderSize.widthPx, renderSize.heightPx, Bitmap.Config.ARGB_8888)
                    try {
                        image.eraseColor(Color.WHITE)
                        page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        image
                    } catch (error: Exception) {
                        image.recycle()
                        throw error
                    }
                }
                Result.success(bitmap)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(mapPdfError(error))
            } finally {
                val shouldClose = synchronized(lifecycle) {
                    rendering = false
                    closeRequested
                }
                if (shouldClose) closeRenderer()
            }
        }
    }

    override fun close() {
        val shouldClose = synchronized(lifecycle) {
            if (closeRequested) return
            closeRequested = true
            !rendering
        }
        if (shouldClose) closeRenderer()
    }

    private fun closeRenderer() {
        try {
            // PdfRenderer owns its file descriptor after successful construction.
            pdfRenderer.close()
        } catch (error: Exception) {
            Log.w("AndroidPdfPageSource", "Cannot close PDF renderer", error)
        }
    }

    private fun mapPdfError(error: Throwable): ViewerException {
        return when (error) {
            is ViewerException -> error
            is SecurityException -> ViewerException(
                reason = ViewerFailureReason.PASSWORD_PROTECTED_PDF,
                message = "Tệp PDF được bảo vệ bằng mật khẩu, chưa hỗ trợ xem.",
                cause = error,
            )
            else -> ViewerException(
                reason = ViewerFailureReason.CORRUPT_PDF,
                message = "Không thể hiển thị trang PDF (tệp có thể bị hỏng).",
                cause = error,
            )
        }
    }
}

class AndroidPdfPageSourceFactory(
    private val passwordPdfProvider: () -> Boolean = { false },
) : PdfPageSourceFactory<Bitmap> {

    override suspend fun open(file: File): Result<PdfPageSource<Bitmap>> {
        var opened: AndroidPdfPageSource? = null
        return try {
            withContext(Dispatchers.IO) {
                openSource(file).onSuccess { opened = it }
            }
        } catch (error: CancellationException) {
            opened?.close()
            throw error
        }
    }

    private fun openSource(file: File): Result<AndroidPdfPageSource> {
        if (passwordPdfProvider()) {
            return Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.PASSWORD_PROTECTED_PDF,
                    message = "Tệp PDF được bảo vệ bằng mật khẩu, chưa hỗ trợ xem.",
                )
            )
        }
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val source = AndroidPdfPageSource(renderer)
            renderer = null
            pfd = null
            Result.success(source)
        } catch (se: SecurityException) {
            Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.PASSWORD_PROTECTED_PDF,
                    message = "Tệp PDF được bảo vệ bằng mật khẩu, chưa hỗ trợ xem.",
                    cause = se,
                )
            )
        } catch (missing: FileNotFoundException) {
            Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.UNAVAILABLE,
                    message = "Bản sao PDF không còn trong bộ nhớ đệm. Vui lòng thử lại.",
                    cause = missing,
                )
            )
        } catch (ioe: IOException) {
            Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.CORRUPT_PDF,
                    message = "Tệp PDF bị hỏng hoặc không đúng định dạng.",
                    cause = ioe,
                )
            )
        } catch (iae: IllegalArgumentException) {
            Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.CORRUPT_PDF,
                    message = "Tệp PDF không hợp lệ.",
                    cause = iae,
                )
            )
        } finally {
            val ownedRenderer = renderer
            if (ownedRenderer != null) {
                runCatching { ownedRenderer.close() }
            } else {
                runCatching { pfd?.close() }
            }
        }
    }
}
