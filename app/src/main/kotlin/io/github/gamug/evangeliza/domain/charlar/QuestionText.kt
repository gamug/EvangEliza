package io.github.gamug.evangeliza.domain.charlar

/**
 * Domain layer: the question as it is sent; the chat bubble keeps it as typed
 * (decisions.md, 8).
 */
object QuestionText {
    private val LINE_BREAKS = Regex("[\\n\\r\\u000B\\u000C\\u0085\\u2028\\u2029]+")

    /**
     * Each run of line breaks, with the spaces around it, becomes one space; the ends are
     * trimmed.
     */
    fun oneLine(question: String): String = question.split(LINE_BREAKS)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
}
