package io.github.gamug.evangeliza.data.search.semantic

import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

private const val BUFFER_BYTES = 64 * 1024

/** Data layer: copies one file through a `.part` file and moves it into place only when it is right. */
internal object VerifiedCopy {
    /**
     * Streams [source] into [part], checks the size and SHA-256 against [expected], then moves [part] to [target]
     * in one step. Returns false, with [part] deleted, when they differ. I/O errors are thrown.
     */
    fun copy(source: InputStream, part: File, target: File, expected: AssetEntry): Boolean {
        part.parentFile?.mkdirs()
        target.parentFile?.mkdirs()
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        source.use { input ->
            part.outputStream().use { output ->
                val buffer = ByteArray(BUFFER_BYTES)
                var read = input.read(buffer)
                while (read >= 0) {
                    digest.update(buffer, 0, read)
                    output.write(buffer, 0, read)
                    size += read
                    read = input.read(buffer)
                }
            }
        }
        val matches = size == expected.bytes && hex(digest.digest()) == expected.sha256
        if (matches) {
            move(part, target)
        } else {
            part.delete()
        }
        return matches
    }

    /** Moves [from] over [to] in one step, so a reader never sees half a file. */
    fun move(from: File, to: File) {
        Files.move(
            from.toPath(),
            to.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING
        )
    }

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
}
