package io.github.gamug.evangeliza.core.json

import java.io.Reader

/** A JSON syntax or structure error; the message names the character offset. */
internal class JsonException(message: String) : IllegalArgumentException(message)

/** Marks the end of the input in [JsonLexer.peek] and [JsonLexer.next]. */
internal const val EOF = -1

private const val BUFFER_SIZE = 8192

/** Character access over a [Reader] with offset tracking. It is the lowest layer of [JsonReader]. */
internal class JsonLexer(private val reader: Reader) {
    private val buffer = CharArray(BUFFER_SIZE)
    private var limit = 0
    private var index = 0
    private var consumed = 0L

    /** The number of characters consumed so far. */
    fun offset(): Long = consumed + index

    /** The next character, or [EOF], without consuming it. */
    fun peek(): Int {
        if (index == limit && !fill()) return EOF
        return buffer[index].code
    }

    /** Consumes and returns the next character, or [EOF]. */
    fun next(): Int {
        val c = peek()
        if (c != EOF) index++
        return c
    }

    /** Throws a [JsonException] that names the current offset. */
    fun fail(message: String): Nothing = throw JsonException("$message at offset ${offset()}")

    /** Skips the four whitespace characters that RFC 8259 allows. */
    fun skipWhitespace() {
        while (isJsonWhitespace(peek())) index++
    }

    /** Consumes [expected] or fails. */
    fun expectChar(expected: Char) {
        if (next() != expected.code) fail("expected '$expected'")
    }

    /** Consumes the keyword [word] (true, false, null) or fails. */
    fun expectWord(word: String) {
        for (ch in word) expectChar(ch)
    }

    private fun fill(): Boolean {
        consumed += limit
        index = 0
        val count = reader.read(buffer, 0, buffer.size)
        limit = if (count > 0) count else 0
        return limit > 0
    }
}

private fun isJsonWhitespace(c: Int): Boolean =
    c == ' '.code || c == '\t'.code || c == '\n'.code || c == '\r'.code
