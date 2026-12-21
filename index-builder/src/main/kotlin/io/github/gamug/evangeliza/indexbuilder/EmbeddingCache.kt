package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.StandardCopyOption

private const val MAGIC = "EVZEXPF1"
private const val CACHE_FORMAT = 1
private const val HEADER_BYTES = 16
private const val FLOAT_BYTES = 4

/** What one cached embedding file was made from. Any change makes the cache entry stale. */
data class EmbeddingKey(
    val passage: PassageFormat,
    val version: String,
    val csvSha256: String,
    val modelSha256: String
) {
    fun text(): String = "cache=$CACHE_FORMAT\npassage=${passage.id}\nversion=$version\n" +
        "csvSha256=$csvSha256\nmodelSha256=$modelSha256\ndimension=${PinnedEncoder.DIMENSION}\n"
}

/** [count] float embeddings of [dimension] values, row-major. */
class EmbeddedPassages(val count: Int, val dimension: Int, val values: FloatArray) {
    init {
        require(count >= 1) { "count must be at least 1: $count" }
        require(dimension >= 1) { "dimension must be at least 1: $dimension" }
        require(values.size.toLong() == count.toLong() * dimension) {
            "values has ${values.size} floats, expected $count x $dimension"
        }
    }

    /** A copy of row [index]. */
    fun row(index: Int): FloatArray = values.copyOfRange(index * dimension, (index + 1) * dimension)
}

/**
 * Experimental float embeddings on disk, in a private format that is not adr-019: the app cannot load it. Layout
 * (little endian): magic `EVZEXPF1`, int32 count, int32 dimension, float32 values. Each entry has a `.key` file,
 * written last, that must match the key of the reader.
 */
class EmbeddingCache(private val root: File) {
    private fun data(key: EmbeddingKey) = File(root, "${key.passage.id}/${key.version}.f32")

    private fun keyFile(key: EmbeddingKey) = File(root, "${key.passage.id}/${key.version}.key")

    /** The cached embeddings, or null when there is no entry or it is stale or damaged. */
    fun load(key: EmbeddingKey): EmbeddedPassages? {
        val dataFile = data(key)
        val keyPath = keyFile(key)
        val present = dataFile.isFile && keyPath.isFile
        val valid =
            present && dataFile.length() >= HEADER_BYTES &&
                keyPath.readText(Charsets.UTF_8) == key.text()
        return if (valid) decode(dataFile.readBytes()) else null
    }

    /** Writes the entry. The data is moved into place before the key, so a half written entry never loads. */
    fun store(key: EmbeddingKey, passages: EmbeddedPassages) {
        val target = data(key)
        target.parentFile.mkdirs()
        keyFile(key).delete()
        val buffer =
            ByteBuffer.allocate(HEADER_BYTES + FLOAT_BYTES * passages.values.size)
                .order(ByteOrder.LITTLE_ENDIAN)
        buffer.put(MAGIC.toByteArray(Charsets.US_ASCII))
        buffer.putInt(passages.count)
        buffer.putInt(passages.dimension)
        buffer.asFloatBuffer().put(passages.values)
        val temp = File(target.parentFile, "${target.name}.tmp")
        temp.writeBytes(buffer.array())
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        keyFile(key).writeText(key.text(), Charsets.UTF_8)
    }

    private fun decode(bytes: ByteArray): EmbeddedPassages? {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = ByteArray(MAGIC.length).also { buffer.get(it) }
        val count = buffer.getInt()
        val dimension = buffer.getInt()
        val expectedSize = HEADER_BYTES + FLOAT_BYTES.toLong() * count * dimension
        val shaped = count >= 1 && dimension >= 1 && bytes.size.toLong() == expectedSize
        if (!shaped || String(magic, Charsets.US_ASCII) != MAGIC) return null
        val values = FloatArray(count * dimension)
        buffer.asFloatBuffer().get(values)
        return EmbeddedPassages(count, dimension, values)
    }
}
