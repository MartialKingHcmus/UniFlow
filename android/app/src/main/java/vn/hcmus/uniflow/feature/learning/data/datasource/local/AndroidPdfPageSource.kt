package vn.hcmus.uniflow.feature.learning.data.datasource.local

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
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
    private val parcelFileDescriptor: ParcelFileDescriptor,
    private val pdfRenderer: PdfRenderer,
) : PdfPageSource<Bitmap> {

    private val renderMutex = Mutex()
    private val closed = AtomicBoolean(false)

    override val pageCount: Int
        get() = pdfRenderer.pageCount

    override suspend fun renderPage(
        pageIndex: Int,
        targetWidthPx: Int,
    ): Result<Bitmap> = renderMutex.withLock {
        if (closed.get()) {
            return@withLock Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.UNAVAILABLE,
                    message = "Trình đọc PDF đã đóng.",
                )
            )
        }
        if (pageIndex !in 0 until pageCount) {
            return@withLock Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.CORRUPT_PDF,
                    message = "Số trang PDF không hợp lệ (${pageIndex + 1}/$pageCount).",
                )
            )
        }

        return@withLock withContext(Dispatchers.IO) {
            runCatching {
                pdfRenderer.openPage(pageIndex).use { page ->
                    val renderSize = computePageRenderSize(
                        pageW = page.width,
                        pageH = page.height,
                        targetWidthPx = targetWidthPx,
                    )
                    val bitmap = Bitmap.createBitmap(
                        renderSize.widthPx,
                        renderSize.heightPx,
                        Bitmap.Config.ARGB_8888,
                    )
                    bitmap.eraseColor(Color.WHITE)
                    page.render(
                        bitmap,
                        null,
                        null,
                        PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
                    )
                    bitmap
                }
            }.recoverCatching { error ->
                throw mapPdfError(error)
            }
        }
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            runCatching { pdfRenderer.close() }
            runCatching { parcelFileDescriptor.close() }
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

    override suspend fun open(file: File): Result<PdfPageSource<Bitmap>> = withContext(Dispatchers.IO) {
        if (passwordPdfProvider()) {
            return@withContext Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.PASSWORD_PROTECTED_PDF,
                    message = "Tệp PDF được bảo vệ bằng mật khẩu, chưa hỗ trợ xem.",
                )
            )
        }
        var pfd: ParcelFileDescriptor? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            Result.success(AndroidPdfPageSource(pfd, renderer))
        } catch (se: SecurityException) {
            runCatching { pfd?.close() }
            Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.PASSWORD_PROTECTED_PDF,
                    message = "Tệp PDF được bảo vệ bằng mật khẩu, chưa hỗ trợ xem.",
                    cause = se,
                )
            )
        } catch (ioe: IOException) {
            runCatching { pfd?.close() }
            Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.CORRUPT_PDF,
                    message = "Tệp PDF bị hỏng hoặc không đúng định dạng.",
                    cause = ioe,
                )
            )
        } catch (iae: IllegalArgumentException) {
            runCatching { pfd?.close() }
            Result.failure(
                ViewerException(
                    reason = ViewerFailureReason.CORRUPT_PDF,
                    message = "Tệp PDF không hợp lệ.",
                    cause = iae,
                )
            )
        }
    }
}
