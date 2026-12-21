package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.IndexRejectedException
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import java.io.File
import java.nio.ByteBuffer

/** Data layer: the checks a downloaded file passes before it is used (AC-FR045-02). */
internal object DownloadCheck {
    /**
     * True when the size and SHA-256 match [entry] and the adr-019 header and payload are right for its version.
     * The file is read into the heap on purpose: a mapped buffer would block moving the file on Windows.
     */
    fun passes(file: File, entry: VectorEntry): Boolean =
        file.length() == entry.bytes && matches(file.readBytes(), entry)

    private fun matches(bytes: ByteArray, entry: VectorEntry): Boolean {
        if (Sha256.hex(Sha256.digest(bytes)) != entry.sha256) return false
        val dimension = PinnedIndexIdentity.DIMENSION
        val expected = IndexExpectation(PinnedIndexIdentity.V1, dimension, entry.versionCode)
        return try {
            IndexReader.read(ByteBuffer.wrap(bytes), expected, verifyPayload = true)
            true
        } catch (_: IndexRejectedException) {
            false
        }
    }
}
