package vn.hcmus.uniflow.feature.learning.domain.usecase

import vn.hcmus.uniflow.feature.learning.domain.model.InlineSpan
import vn.hcmus.uniflow.feature.learning.domain.model.MarkdownBlock

private val HEADING_REGEX = Regex("^(#{1,3})\\s+(.*)$")
private val BULLET_REGEX = Regex("^[-*]\\s+(.*)$")
private val ORDERED_REGEX = Regex("^(\\d+)\\.\\s+(.*)$")

fun parseMarkdown(text: String): List<MarkdownBlock> {
    if (text.isBlank()) return emptyList()

    val lines = text.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            val joined = paragraphBuffer.joinToString(" ").trim()
            if (joined.isNotEmpty()) {
                blocks.add(MarkdownBlock.Paragraph(parseInlineSpans(joined)))
            }
            paragraphBuffer.clear()
        }
    }

    var index = 0
    while (index < lines.size) {
        val rawLine = lines[index]
        val trimmed = rawLine.trim()

        if (trimmed.startsWith("```")) {
            flushParagraph()
            val language = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            index++
            while (index < lines.size && !lines[index].trim().startsWith("```")) {
                codeLines.add(lines[index])
                index++
            }
            blocks.add(
                MarkdownBlock.CodeBlock(
                    language = language,
                    code = codeLines.joinToString("\n"),
                )
            )
            index++
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            index++
            continue
        }

        val headingMatch = HEADING_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            val level = headingMatch.groupValues[1].length.coerceIn(1, 3)
            val content = headingMatch.groupValues[2].trim()
            blocks.add(MarkdownBlock.Heading(level = level, spans = parseInlineSpans(content)))
            index++
            continue
        }

        val bulletMatch = BULLET_REGEX.matchEntire(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            blocks.add(MarkdownBlock.BulletItem(spans = parseInlineSpans(bulletMatch.groupValues[1])))
            index++
            continue
        }

        val orderedMatch = ORDERED_REGEX.matchEntire(trimmed)
        if (orderedMatch != null) {
            flushParagraph()
            val num = orderedMatch.groupValues[1].toIntOrNull() ?: 1
            blocks.add(
                MarkdownBlock.OrderedItem(
                    number = num,
                    spans = parseInlineSpans(orderedMatch.groupValues[2]),
                )
            )
            index++
            continue
        }

        paragraphBuffer.add(trimmed)
        index++
    }

    flushParagraph()
    return blocks
}

internal fun parseInlineSpans(input: String): List<InlineSpan> {
    if (input.isEmpty()) return emptyList()
    val result = mutableListOf<InlineSpan>()
    val plain = StringBuilder()
    var i = 0

    fun flushPlain() {
        if (plain.isNotEmpty()) {
            result.add(InlineSpan.Text(plain.toString()))
            plain.clear()
        }
    }

    while (i < input.length) {
        if (input.startsWith("**", i)) {
            val close = input.indexOf("**", startIndex = i + 2)
            if (close > i + 2) {
                flushPlain()
                result.add(InlineSpan.Bold(input.substring(i + 2, close)))
                i = close + 2
                continue
            }
        }

        if (input[i] == '`') {
            val close = input.indexOf('`', startIndex = i + 1)
            if (close > i + 1) {
                flushPlain()
                result.add(InlineSpan.InlineCode(input.substring(i + 1, close)))
                i = close + 1
                continue
            }
        }

        if (input[i] == '*' || input[i] == '_') {
            val delimiter = input[i]
            val close = input.indexOf(delimiter, startIndex = i + 1)
            if (close > i + 1) {
                flushPlain()
                result.add(InlineSpan.Italic(input.substring(i + 1, close)))
                i = close + 1
                continue
            }
        }

        plain.append(input[i])
        i++
    }

    flushPlain()
    return result
}
