package vn.hcmus.uniflow.feature.learning.domain.model

sealed interface InlineSpan {
    data class Text(val text: String) : InlineSpan

    data class Bold(val text: String) : InlineSpan

    data class Italic(val text: String) : InlineSpan

    data class InlineCode(val text: String) : InlineSpan
}

sealed interface MarkdownBlock {
    data class Heading(
        val level: Int,
        val spans: List<InlineSpan>,
    ) : MarkdownBlock

    data class Paragraph(
        val spans: List<InlineSpan>,
    ) : MarkdownBlock

    data class BulletItem(
        val spans: List<InlineSpan>,
    ) : MarkdownBlock

    data class OrderedItem(
        val number: Int,
        val spans: List<InlineSpan>,
    ) : MarkdownBlock

    data class CodeBlock(
        val language: String,
        val code: String,
    ) : MarkdownBlock
}

enum class MarkdownFormat {
    BOLD,
    BULLET_LIST,
    HEADING,
    CODE_BLOCK,
}

data class TextSelectionRange(
    val start: Int,
    val end: Int,
)

data class FormattedTextResult(
    val text: String,
    val selection: TextSelectionRange,
)
