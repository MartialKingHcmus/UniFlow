package vn.hcmus.uniflow.feature.learning.domain.usecase

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import vn.hcmus.uniflow.feature.learning.domain.model.TextPreviewResult
import vn.hcmus.uniflow.feature.learning.domain.model.ViewerLimits

fun readTextPreview(
    input: InputStream,
    maxBytes: Int = ViewerLimits.MAX_TEXT_PREVIEW_BYTES,
): TextPreviewResult {
    val safeMax = maxBytes.coerceAtLeast(0)
    if (safeMax == 0) {
        val hasAny = input.read() != -1
        return TextPreviewResult(content = "", truncated = hasAny)
    }

    val buffer = ByteArrayOutputStream(minOf(safeMax, 8192))
    val chunk = ByteArray(4096)
    var totalRead = 0
    var truncated = false

    while (totalRead <= safeMax) {
        val remainingToRead = (safeMax + 1) - totalRead
        val n = input.read(chunk, 0, minOf(chunk.size, remainingToRead))
        if (n == -1) break
        if (totalRead + n > safeMax) {
            val allowed = safeMax - totalRead
            if (allowed > 0) {
                buffer.write(chunk, 0, allowed)
            }
            truncated = true
            break
        }
        buffer.write(chunk, 0, n)
        totalRead += n
    }

    val raw = buffer.toByteArray()
    val validLength = if (truncated) trimIncompleteUtf8Tail(raw) else raw.size
    val text = String(raw, 0, validLength, StandardCharsets.UTF_8)
    return TextPreviewResult(content = text, truncated = truncated)
}

/**
 * Avoids splitting a multi-byte UTF-8 sequence (e.g. Vietnamese characters) at the cutoff byte.
 */
private fun trimIncompleteUtf8Tail(bytes: ByteArray): Int {
    if (bytes.isEmpty()) return 0
    var index = bytes.size - 1
    var continuationCount = 0
    while (index >= 0 && (bytes[index].toInt() and 0xC0) == 0x80 && continuationCount < 3) {
        continuationCount++
        index--
    }
    if (index < 0) return 0
    val lead = bytes[index].toInt() and 0xFF
    val expectedTotal = when {
        (lead and 0x80) == 0 -> 1
        (lead and 0xE0) == 0xC0 -> 2
        (lead and 0xF0) == 0xE0 -> 3
        (lead and 0xF8) == 0xF0 -> 4
        else -> 1
    }
    val actualTotal = bytes.size - index
    return if (actualTotal < expectedTotal) index else bytes.size
}
