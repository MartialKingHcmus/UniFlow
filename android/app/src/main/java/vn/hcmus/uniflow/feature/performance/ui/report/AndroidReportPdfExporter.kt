package vn.hcmus.uniflow.feature.performance.ui.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.feature.performance.domain.usecase.PaginatedReportDocument
import vn.hcmus.uniflow.feature.performance.domain.usecase.PaginatedReportPage
import vn.hcmus.uniflow.feature.performance.domain.usecase.ReportLayoutBlock
import vn.hcmus.uniflow.feature.performance.domain.usecase.ReportPageSpec

/**
 * Renders [PaginatedReportDocument] directly into multi-page A4 PDF (595x842 pt) via
 * Android `PdfDocument` and supports both SAF export, app-private archival, and `PrintManager`.
 */
object AndroidReportPdfExporter {

    suspend fun exportToStream(
        doc: PaginatedReportDocument,
        output: OutputStream,
        spec: ReportPageSpec = ReportPageSpec()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val pdf = buildPdfDocument(doc, spec)
            try {
                pdf.writeTo(output)
            } finally {
                pdf.close()
            }
        }
    }

    suspend fun exportToAppFile(
        context: Context,
        versionId: String,
        doc: PaginatedReportDocument,
        spec: ReportPageSpec = ReportPageSpec()
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "reports").apply { mkdirs() }
            val outFile = File(dir, "$versionId.pdf")
            FileOutputStream(outFile).use { fos ->
                val pdf = buildPdfDocument(doc, spec)
                try {
                    pdf.writeTo(fos)
                } finally {
                    pdf.close()
                }
            }
            outFile
        }
    }

    fun printReport(
        context: Context,
        doc: PaginatedReportDocument,
        spec: ReportPageSpec = ReportPageSpec()
    ): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val jobName = "UniFlow_${doc.title.take(32)}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("${doc.title}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(doc.pages.size)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = buildPdfDocument(doc, spec)
                try {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (t: Throwable) {
                    callback.onWriteFailed(t.message ?: "Lỗi in báo cáo")
                } finally {
                    pdf.close()
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
        return true
    }

    internal fun buildPdfDocument(
        doc: PaginatedReportDocument,
        spec: ReportPageSpec = ReportPageSpec()
    ): PdfDocument {
        val pdf = PdfDocument()
        val widthPx = spec.widthPt.toInt()
        val heightPx = spec.heightPt.toInt()
        doc.pages.forEach { pageModel ->
            val pageInfo = PdfDocument.PageInfo.Builder(widthPx, heightPx, pageModel.pageNumber).create()
            val page = pdf.startPage(pageInfo)
            drawPage(page.canvas, pageModel, spec)
            pdf.finishPage(page)
        }
        return pdf
    }

    private fun drawPage(canvas: Canvas, page: PaginatedReportPage, spec: ReportPageSpec) {
        val left = spec.marginPt
        val right = spec.widthPt - spec.marginPt
        val maxTextWidth = spec.contentWidthPt
        var cursorY = spec.marginPt + 12f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#374151")
            textSize = 10f
        }
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B45309")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            strokeWidth = 0.8f
        }
        val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
        }
        val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E7EB")
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 8f
        }

        page.blocks.forEach { block ->
            when (block) {
                is ReportLayoutBlock.HeaderBlock -> {
                    cursorY = drawWrappedLines(canvas, block.title, left, cursorY, maxTextWidth, titlePaint, 18f)
                    cursorY = drawWrappedLines(canvas, block.subtitle, left, cursorY, maxTextWidth, bodyPaint, 14f)
                    if (block.includeSimulationBanner) {
                        cursorY = drawWrappedLines(
                            canvas,
                            "[MÔ PHỎNG] Báo cáo có chứa kịch bản giả định, tách biệt với bảng điểm thực tế.",
                            left,
                            cursorY + 2f,
                            maxTextWidth,
                            bannerPaint,
                            13f
                        )
                    }
                    canvas.drawLine(left, cursorY, right, cursorY, borderPaint)
                    cursorY += block.gapAfterPt
                }

                is ReportLayoutBlock.SummaryCardBlock -> {
                    block.lines.forEach { line ->
                        cursorY = drawWrappedLines(canvas, "• $line", left + 6f, cursorY, maxTextWidth - 6f, bodyPaint, 14f)
                    }
                    cursorY += block.gapAfterPt
                }

                is ReportLayoutBlock.ChartBlock -> {
                    cursorY = drawWrappedLines(canvas, block.title, left, cursorY, maxTextWidth, headingPaint, 15f)
                    block.bars.forEach { (label, ratio) ->
                        val clamped = ratio.coerceIn(0f, 1f)
                        canvas.drawText(label.take(24), left, cursorY + 9f, bodyPaint)
                        val barLeft = left + 150f
                        val barWidth = (maxTextWidth - 195f).coerceAtLeast(60f)
                        canvas.drawRect(barLeft, cursorY + 1f, barLeft + barWidth, cursorY + 11f, barTrackPaint)
                        canvas.drawRect(barLeft, cursorY + 1f, barLeft + barWidth * clamped, cursorY + 11f, barFillPaint)
                        canvas.drawText("${(clamped * 100).toInt()}%", barLeft + barWidth + 6f, cursorY + 9f, bodyPaint)
                        cursorY += 18f
                    }
                    cursorY += block.gapAfterPt
                }

                is ReportLayoutBlock.TableChunkBlock -> {
                    val headingText = if (block.isSimulation) "[MÔ PHỎNG] ${block.title}" else block.title
                    cursorY = drawWrappedLines(canvas, headingText, left, cursorY, maxTextWidth, headingPaint, 15f)
                    val colCount = block.headers.size.coerceAtLeast(1)
                    val colWidth = maxTextWidth / colCount
                    block.headers.forEachIndexed { idx, h ->
                        canvas.drawText(h.take(18), left + idx * colWidth + 2f, cursorY + 10f, headingPaint)
                    }
                    cursorY += 15f
                    canvas.drawLine(left, cursorY, right, cursorY, borderPaint)
                    cursorY += 4f
                    block.rows.forEach { row ->
                        row.forEachIndexed { idx, cell ->
                            if (idx < colCount) {
                                canvas.drawText(cell.take(24), left + idx * colWidth + 2f, cursorY + 10f, bodyPaint)
                            }
                        }
                        cursorY += 18f
                    }
                    cursorY += block.gapAfterPt
                }

                is ReportLayoutBlock.TextBlock -> {
                    val heading = if (block.isSimulation) "[MÔ PHỎNG] ${block.heading}" else block.heading
                    cursorY = drawWrappedLines(canvas, heading, left, cursorY, maxTextWidth, headingPaint, 15f)
                    block.paragraphs.forEach { p ->
                        cursorY = drawWrappedLines(canvas, p, left, cursorY, maxTextWidth, bodyPaint, 13f)
                    }
                    cursorY += block.gapAfterPt
                }
            }
        }

        val footerY = spec.heightPt - spec.marginPt
        canvas.drawLine(left, footerY - 14f, right, footerY - 14f, borderPaint)
        drawWrappedLines(canvas, page.footerText, left, footerY - 2f, maxTextWidth, footerPaint, 10f)
    }

    private fun drawWrappedLines(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        var y = startY
        val words = text.split(' ')
        val current = StringBuilder()
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(w)
            } else {
                if (current.isNotEmpty()) {
                    canvas.drawText(current.toString(), x, y, paint)
                    y += lineHeight
                    current.clear()
                }
                current.append(w)
            }
        }
        if (current.isNotEmpty()) {
            canvas.drawText(current.toString(), x, y, paint)
            y += lineHeight
        }
        return y
    }
}
