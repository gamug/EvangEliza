package io.github.gamug.evangeliza.core.bible

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.Reader
import java.nio.ByteBuffer

private const val BOM = "\uFEFF"
private const val NEWLINE = '\n'.code
private const val END = -1

/**
 * Decodes strict UTF-8 one line at a time, so that a decoding error is raised when the scanner reaches the bad line
 * and not when a larger buffer is filled. A line feed byte never occurs inside a multi-byte UTF-8 sequence.
 */
internal class Utf8LineReader(input: InputStream) : Reader() {
    private val bytes = BufferedInputStream(input)
    private val decoder = Charsets.UTF_8.newDecoder()
    private var current = ""
    private var position = 0
    private var atStart = true

    override fun read(): Int =
        if (position == current.length && !fill()) END else current[position++].code

    override fun read(buffer: CharArray, offset: Int, length: Int): Int {
        var count = 0
        if (length > 0 && position == current.length && !fill()) {
            count = END
        } else if (length > 0) {
            count = minOf(length, current.length - position)
            current.toCharArray(buffer, offset, position, position + count)
            position += count
        }
        return count
    }

    override fun close() = bytes.close()

    private fun fill(): Boolean {
        val line = ByteArrayOutputStream()
        var next = bytes.read()
        while (next != -1) {
            line.write(next)
            next = if (next == NEWLINE) -1 else bytes.read()
        }
        if (line.size() == 0) return false
        var decoded = decoder.decode(ByteBuffer.wrap(line.toByteArray())).toString()
        if (atStart) decoded = decoded.removePrefix(BOM)
        atStart = false
        current = decoded
        position = 0
        return current.isNotEmpty() || fill()
    }
}
