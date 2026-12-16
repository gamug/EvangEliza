package io.github.gamug.evangeliza.core.tokenizer

/** An added token of tokenizer.json that the splitter finds in raw text. */
internal class AddedToken(val content: String, val id: Int, val lstrip: Boolean)

/** A piece of the input: plain [text], or the added token [specialId] (then [text] is its content). */
internal class Segment(val text: String, val specialId: Int = NOT_SPECIAL) {
    val isSpecial: Boolean get() = specialId != NOT_SPECIAL

    companion object {
        const val NOT_SPECIAL = -1
    }
}

/** Splits raw text around added tokens before normalization, leftmost match first, longest on a tie. */
internal class AddedTokenSplitter(tokens: List<AddedToken>) {
    private val byFirstChar: Map<Char, List<AddedToken>> =
        tokens.filter { it.content.isNotEmpty() }
            .sortedByDescending { it.content.length }
            .groupBy { it.content[0] }

    /** Returns the segments in order; empty text segments are dropped. */
    fun split(text: String): List<Segment> {
        val segments = ArrayList<Segment>()
        var previousEnd = 0
        var index = 0
        while (index < text.length) {
            val token = longestAt(text, index)
            if (token == null) {
                index++
                continue
            }
            val start = if (token.lstrip) stripLeft(text, index, previousEnd) else index
            if (start > previousEnd) segments.add(Segment(text.substring(previousEnd, start)))
            segments.add(Segment(token.content, token.id))
            index += token.content.length
            previousEnd = index
        }
        if (previousEnd < text.length) segments.add(Segment(text.substring(previousEnd)))
        return segments
    }

    private fun longestAt(text: String, index: Int): AddedToken? =
        byFirstChar[text[index]]?.firstOrNull { text.startsWith(it.content, index) }

    private fun stripLeft(text: String, from: Int, limit: Int): Int {
        var start = from
        while (start > limit && isUnicodeWhiteSpace(text[start - 1])) start--
        return start
    }
}
