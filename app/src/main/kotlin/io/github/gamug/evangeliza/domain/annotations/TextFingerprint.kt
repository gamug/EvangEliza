package io.github.gamug.evangeliza.domain.annotations

import java.security.MessageDigest

/** Domain layer: the SHA-256 of highlighted words, so that no Bible text is stored with them. */
object TextFingerprint {
    /**
     * Lowercase hex of the words from [start] to [end], the piece of each verse joined with a line
     * feed. [texts] maps verse numbers to verbatim text. Null when a verse is missing, an offset is
     * out of range, or the run is empty.
     */
    fun of(texts: Map<Int, String>, start: TextPoint, end: TextPoint): String? {
        val pieces = if (start < end) pieces(texts, start, end) else null
        return pieces?.takeIf { run -> run.any { it.isNotEmpty() } }
            ?.let { sha256(it.joinToString("\n")) }
    }

    private fun pieces(texts: Map<Int, String>, start: TextPoint, end: TextPoint): List<String>? {
        val pieces = (start.verse..end.verse).mapNotNull { verse ->
            texts[verse]?.let { text ->
                val from = if (verse == start.verse) start.offset else 0
                val to = if (verse == end.verse) end.offset else text.length
                if (from <= to && to <= text.length) text.substring(from, to) else null
            }
        }
        return pieces.takeIf { it.size == end.verse - start.verse + 1 }
    }

    private fun sha256(text: String): String = MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}
