package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.FormattedTextResult
import vn.hcmus.uniflow.feature.learning.domain.model.MarkdownFormat
import vn.hcmus.uniflow.feature.learning.domain.model.TextSelectionRange

fun applyMarkdownFormat(
    text: String,
    selection: TextSelectionRange,
    format: MarkdownFormat,
): FormattedTextResult {
    val start = minOf(selection.start, selection.end).coerceIn(0, text.length)
    val end = maxOf(selection.start, selection.end).coerceIn(0, text.length)

    return when (format) {
        MarkdownFormat.BOLD -> applyWrap(text, start, end, prefix = "**", suffix = "**")
        MarkdownFormat.BULLET_LIST -> applyLinePrefix(text, start, end, prefix = "- ")
        MarkdownFormat.HEADING -> applyLinePrefix(text, start, end, prefix = "## ")
        MarkdownFormat.CODE_BLOCK -> applyCodeBlock(text, start, end)
    }
}

private fun applyWrap(
    text: String,
    start: Int,
    end: Int,
    prefix: String,
    suffix: String,
): FormattedTextResult {
    val before = text.substring(0, start)
    val selected = text.substring(start, end)
    val after = text.substring(end)

    val newText = before + prefix + selected + suffix + after
    val newSelection = if (start == end) {
        val cursor = start + prefix.length
        TextSelectionRange(cursor, cursor)
    } else {
        TextSelectionRange(start + prefix.length, end + prefix.length)
    }
    return FormattedTextResult(text = newText, selection = newSelection)
}

private fun applyLinePrefix(
    text: String,
    start: Int,
    end: Int,
    prefix: String,
): FormattedTextResult {
    val lineStart = text.lastIndexOf('\n', startIndex = (start - 1).coerceAtLeast(0))
        .let { if (start == 0 || it < 0) 0 else it + 1 }

    val existingLine = text.substring(lineStart)
    if (existingLine.startsWith(prefix)) {
        return FormattedTextResult(text = text, selection = TextSelectionRange(start, end))
    }

    val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
    return FormattedTextResult(
        text = newText,
        selection = TextSelectionRange(start + prefix.length, end + prefix.length),
    )
}

private fun applyCodeBlock(
    text: String,
    start: Int,
    end: Int,
): FormattedTextResult {
    val before = text.substring(0, start)
    val selected = text.substring(start, end)
    val after = text.substring(end)

    val needsLeadingNewline = before.isNotEmpty() && !before.endsWith('\n')
    val needsTrailingNewline = after.isNotEmpty() && !after.startsWith('\n')
    val leading = if (needsLeadingNewline) "\n" else ""
    val trailing = if (needsTrailingNewline) "\n" else ""

    val openFence = "${leading}```\n"
    val closeFence = "\n```$trailing"

    val newText = before + openFence + selected + closeFence + after
    val innerStart = before.length + openFence.length
    val innerEnd = innerStart + selected.length
    return FormattedTextResult(
        text = newText,
        selection = TextSelectionRange(innerStart, innerEnd),
    )
}
