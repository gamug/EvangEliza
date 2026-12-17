package io.github.gamug.evangeliza.domain.bible

import java.io.FilterInputStream
import java.io.InputStream
import java.security.MessageDigest

private const val END = -1

/** Domain layer: counts and hashes (SHA-256) the bytes that are read through it. */
internal class DigestingStream(input: InputStream) : FilterInputStream(input) {
    private val digest = MessageDigest.getInstance("SHA-256")

    var count: Long = 0L
        private set

    override fun read(): Int {
        val next = super.read()
        if (next != END) {
            digest.update(next.toByte())
            count++
        }
        return next
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val read = super.read(buffer, offset, length)
        if (read > 0) {
            digest.update(buffer, offset, read)
            count += read
        }
        return read
    }

    // Skipped bytes would not be hashed, so skipping is refused.
    override fun skip(n: Long): Long = 0L

    override fun markSupported(): Boolean = false

    /** The hash in lowercase hexadecimal of everything read so far. Call it once, at the end. */
    fun sha256(): String = digest.digest().joinToString("") { "%02x".format(it) }
}
