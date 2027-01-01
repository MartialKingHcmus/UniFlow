package vn.hcmus.uniflow.feature.learning.data.datasource.local

import android.graphics.pdf.PdfDocument
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidPdfPageSourceTest {
    @Test
    fun renderAtTwoWidthsAndCloseDuringPageRequests() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("viewer-test", ".pdf", context.cacheDir)
        try {
            val pdf = PdfDocument()
            try {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(600, 800, 1).create())
                pdf.finishPage(page)
                file.outputStream().use(pdf::writeTo)
            } finally {
                pdf.close()
            }

            val source = AndroidPdfPageSourceFactory().open(file).getOrThrow()
            try {
                assertEquals(1, source.pageCount)
                for (width in listOf(360, 720)) {
                    val bitmap = source.renderPage(0, width).getOrThrow()
                    assertEquals(width, bitmap.width)
                    bitmap.recycle()
                }

                val inFlight = async(Dispatchers.Default) { source.renderPage(0, 1080) }
                source.close()
                inFlight.await().getOrNull()?.recycle()
                assertEquals(1, source.pageCount)
                assertTrue(source.renderPage(0, 360).isFailure)
            } finally {
                source.close()
            }
        } finally {
            file.delete()
        }
        Unit
    }
}
