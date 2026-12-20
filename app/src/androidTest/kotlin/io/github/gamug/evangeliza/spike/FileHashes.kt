package io.github.gamug.evangeliza.spike

import java.io.File
import java.security.MessageDigest

private const val BUFFER_BYTES = 1024 * 1024

/** SHA-256 of large files. */
object FileHashes {
    /** The SHA-256 of [file] in lowercase hex, read in 1 MiB blocks. */
    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_BYTES)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
