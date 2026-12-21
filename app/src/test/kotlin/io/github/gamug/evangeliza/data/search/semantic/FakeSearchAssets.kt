package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.data.bible.AssetOpener
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/** Test helper: invented bundled files with the manifests the build would write. */
class FakeSearchAssets : AssetOpener {
    val files = mutableMapOf<String, ByteArray>()
    var opens = 0
    var failReadsOf: String? = null

    override fun open(path: String): InputStream {
        val bytes = files[path] ?: throw FileNotFoundException(path)
        if (!path.endsWith("manifest.properties")) opens++
        if (path == failReadsOf) return FailingStream()
        return ByteArrayInputStream(bytes)
    }

    override fun list(directory: String): List<String> = files.keys
        .filter { it.startsWith("$directory/") }
        .map { it.removePrefix("$directory/") }

    /** Puts [content] in [directory] and rewrites that folder's manifest. */
    fun put(directory: String, name: String, content: ByteArray) {
        files["$directory/$name"] = content
        writeManifest(directory)
    }

    fun writeManifest(directory: String) {
        val lines = files
            .filterKeys { it.startsWith("$directory/") && !it.endsWith("manifest.properties") }
            .toSortedMap()
            .flatMap { (path, bytes) ->
                val key = path.substringAfterLast('/').substringBeforeLast('.')
                listOf("$key.bytes=${bytes.size}", "$key.sha256=${sha256(bytes)}")
            }
        files["$directory/manifest.properties"] =
            (listOf("format=1") + lines).joinToString("\n", postfix = "\n").toByteArray()
    }

    fun text(path: String): String = String(requireNotNull(files[path]))

    private class FailingStream : InputStream() {
        override fun read(): Int = throw IOException("disk error")
    }

    companion object {
        const val MODEL = "search/model"
        const val INDEX = "search/index"
        const val ONNX = "intfloat-multilingual-e5-small_quantized.onnx"
        const val INDEX_FILE = "rvg_2004.vec"

        fun sha256(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
                "%02x".format(it)
            }

        /** All five files, with invented content. */
        fun complete(): FakeSearchAssets = FakeSearchAssets().apply {
            put(MODEL, ONNX, "onnx".toByteArray())
            put(MODEL, "tokenizer.json", "tokenizer".toByteArray())
            put(MODEL, "tokenizer_config.json", "tokenizer-config".toByteArray())
            put(MODEL, "config.json", "config".toByteArray())
            put(INDEX, INDEX_FILE, "index".toByteArray())
        }

        val ONNX_SHA256 = sha256("onnx".toByteArray())
    }
}
