package vn.hcmus.uniflow.feature.performance.ui.conduct

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.hcmus.uniflow.feature.performance.domain.model.ConductEvidenceRef
import vn.hcmus.uniflow.feature.performance.domain.usecase.EvidenceImageSizing

/**
 * Decodes, downscales (`<= 1280px`), optionally stamps a non-authoritative memo timestamp,
 * and compresses conduct evidence images to WebP inside app-private `filesDir/conduct_evidence`.
 */
object AndroidEvidenceImageHelper {

    suspend fun processUriToWebp(
        context: Context,
        uri: Uri,
        entryId: String,
        stampMemoTimestamp: Boolean
    ): Result<ConductEvidenceRef> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: error("Không thể đọc ảnh từ thiết bị.")
            processBitmapToWebp(context, bitmap, entryId, stampMemoTimestamp)
        }
    }

    suspend fun processBitmapToWebp(
        context: Context,
        sourceBitmap: Bitmap,
        entryId: String,
        stampMemoTimestamp: Boolean
    ): ConductEvidenceRef = withContext(Dispatchers.IO) {
        val (targetW, targetH) = EvidenceImageSizing.computeScaledSize(sourceBitmap.width, sourceBitmap.height)
        val scaled = if (targetW == sourceBitmap.width && targetH == sourceBitmap.height) {
            sourceBitmap.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            sourceBitmap.scale(targetW, targetH, filter = true).let { bmp ->
                if (bmp.isMutable) bmp else bmp.copy(Bitmap.Config.ARGB_8888, true)
            }
        }

        if (stampMemoTimestamp) {
            val canvas = Canvas(scaled)
            val stamp = "UniFlow ghi nhớ: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}"
            val bgPaint = Paint().apply { color = Color.argb(165, 17, 24, 39) }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (scaled.width / 36f).coerceIn(14f, 28f)
            }
            val barH = textPaint.textSize + 18f
            canvas.drawRect(0f, scaled.height - barH, scaled.width.toFloat(), scaled.height.toFloat(), bgPaint)
            canvas.drawText(stamp, 14f, scaled.height - 10f, textPaint)
        }

        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        var chosenBytes = ByteArray(0)
        for (quality in listOf(80, 65, 50, 35)) {
            val baos = ByteArrayOutputStream()
            scaled.compress(format, quality, baos)
            chosenBytes = baos.toByteArray()
            if (chosenBytes.size <= EvidenceImageSizing.TARGET_MAX_BYTES) break
        }

        val dir = File(context.filesDir, "conduct_evidence").apply { mkdirs() }
        val fileName = "${entryId}.webp"
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { fos ->
            fos.write(chosenBytes)
        }

        ConductEvidenceRef(
            localPath = outFile.absolutePath,
            fileName = fileName,
            compressedBytes = chosenBytes.size,
            storagePath = null,
            hasTimestampMemo = stampMemoTimestamp,
            disclaimer = EvidenceImageSizing.TIMESTAMP_DISCLAIMER
        )
    }
}
