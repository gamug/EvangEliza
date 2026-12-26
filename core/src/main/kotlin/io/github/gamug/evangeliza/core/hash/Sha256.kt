package io.github.gamug.evangeliza.core.hash

import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest

private const val ALGORITHM = "SHA-256"
private const val FILE_CHUNK = 64 * 1024
private const val HEX_RADIX = 16
private const val NIBBLE_BITS = 4
private const val NIBBLE_MASK = 0x0F
private const val BYTE_MASK = 0xFF

/** SHA-256 helpers for the pinned model file and the index payload (adr-020, adr-019). */
object Sha256 {
    /** Size of a SHA-256 digest in bytes. */
    const val SIZE_BYTES = 32

    fun digest(bytes: ByteArray): ByteArray = MessageDigest.getInstance(ALGORITHM).digest(bytes)

    /** Hashes the remaining bytes of [buffer]. The position and limit of [buffer] do not change. */
    fun digest(buffer: ByteBuffer): ByteArray {
        val md = MessageDigest.getInstance(ALGORITHM)
        md.update(buffer.duplicate())
        return md.digest()
    }

    /** Hashes [file] in 64 KB chunks, so a large file never sits in memory. */
    fun ofFile(file: File): ByteArray {
        val md = MessageDigest.getInstance(ALGORITHM)
        val chunk = ByteArray(FILE_CHUNK)
        file.inputStream().use { input ->
            while (true) {
                val n = input.read(chunk)
                if (n < 0) break
                md.update(chunk, 0, n)
            }
        }
        return md.digest()
    }

    /** Lower-case hexadecimal form of [bytes]. */
    fun hex(bytes: ByteArray): String {
        val out = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and BYTE_MASK
            out.append(Character.forDigit(v ushr NIBBLE_BITS, HEX_RADIX))
            out.append(Character.forDigit(v and NIBBLE_MASK, HEX_RADIX))
        }
        return out.toString()
    }

    /** Parses a 64-character lower-case hexadecimal digest. Throws [IllegalArgumentException] for anything else. */
    fun fromHex(hex: String): ByteArray {
        require(hex.length == SIZE_BYTES * 2 && hex.all { it in '0'..'9' || it in 'a'..'f' }) {
            "not a lower-case SHA-256 hex digest"
        }
        return ByteArray(SIZE_BYTES) { i ->
            (
                (Character.digit(hex[2 * i], HEX_RADIX) shl NIBBLE_BITS) or
                    Character.digit(hex[2 * i + 1], HEX_RADIX)
                )
                .toByte()
        }
    }
}
