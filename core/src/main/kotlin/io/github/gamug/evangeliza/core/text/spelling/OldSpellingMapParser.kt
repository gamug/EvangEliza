package io.github.gamug.evangeliza.core.text.spelling

import io.github.gamug.evangeliza.core.text.TextNormalizer

/** Why an old-spelling map was rejected. */
enum class OldSpellingMapError {
    FIELD_COUNT,
    BLANK,
    NOT_NORMALIZED,
    MULTI_WORD,
    IDENTITY,
    DUPLICATE,
    CHAIN,
    UNSORTED
}

/** A malformed old-spelling map. [line] is the 1-based line of the offending entry. */
class OldSpellingMapException(val reason: OldSpellingMapError, val line: Int) :
    IllegalArgumentException("line $line: $reason")

/**
 * Parses the old-spelling map: lines of `variant TAB modern`, UTF-8 with LF line ends, strictly sorted by variant.
 * Lines that start with `#` are comments. Every word is already normalized (so normalizing is idempotent), is one
 * word, differs from its pair, and no modern form is also a variant (no chains).
 */
object OldSpellingMapParser {
    fun parse(text: String): Map<String, String> {
        val entries = LinkedHashMap<String, String>()
        val lineOf = HashMap<String, Int>()
        var previous = ""
        val lines = text.replace("\r\n", "\n").split('\n').let {
            if (it.last().isEmpty()) it.dropLast(1) else it
        }
        for ((index, line) in lines.withIndex()) {
            if (line.startsWith("#")) continue
            val number = index + 1
            val (key, value) = fields(line, number)
            check(key, value, number)
            if (key in entries) fail(OldSpellingMapError.DUPLICATE, number)
            if (key < previous) fail(OldSpellingMapError.UNSORTED, number)
            entries[key] = value
            lineOf[key] = number
            previous = key
        }
        for ((key, value) in entries) {
            if (value in entries) fail(OldSpellingMapError.CHAIN, lineOf.getValue(key))
        }
        return entries
    }

    private fun fields(line: String, number: Int): Pair<String, String> {
        val parts = line.split('\t')
        if (parts.size != 2) fail(OldSpellingMapError.FIELD_COUNT, number)
        return parts[0] to parts[1]
    }

    private fun check(key: String, value: String, number: Int) {
        if (key.isBlank() || value.isBlank()) fail(OldSpellingMapError.BLANK, number)
        if (TextNormalizer.normalizeWithoutMap(key) != key ||
            TextNormalizer.normalizeWithoutMap(value) != value
        ) {
            fail(OldSpellingMapError.NOT_NORMALIZED, number)
        }
        if (' ' in key || ' ' in value) fail(OldSpellingMapError.MULTI_WORD, number)
        if (key == value) fail(OldSpellingMapError.IDENTITY, number)
    }

    private fun fail(reason: OldSpellingMapError, line: Int): Nothing =
        throw OldSpellingMapException(reason, line)
}
