package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvReader
import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexIdentity
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Name of the pinned model file inside the model folder (adr-012). */
const val MODEL_FILE_NAME = "intfloat-multilingual-e5-small_quantized.onnx"

/** Opens the model as an [EncoderSession]. */
fun interface EncoderFactory {
    fun open(modelFile: File): EncoderSession
}

/** Loads the tokenizer from the model folder. */
fun interface TokenizerFactory {
    fun load(modelDir: File): PassageTokenizer
}

/** One finished index file: its name, size, full-file SHA-256 and row count. */
data class BuiltIndex(
    val version: String,
    val file: File,
    val size: Long,
    val sha256: String,
    val rows: Int
)

/**
 * Builds the index of every version in [options]. The model file must match the SHA-256 in [identity] (adr-012), or
 * nothing is built. Each file is written to a temporary name, read back with every check including the payload hash,
 * and only then moved into place. [log] receives progress lines: versions, counts and sizes, never verse text.
 */
class IndexBuildRunner(
    private val options: BuildOptions,
    private val encoders: EncoderFactory,
    private val tokenizers: TokenizerFactory,
    private val identity: IndexIdentity = PinnedIndexIdentity.V1,
    private val log: (String) -> Unit = {}
) {
    /**
     * Returns one [BuiltIndex] per version, in order. Throws [IllegalStateException] for a model that is not the
     * pinned one.
     */
    fun run(): List<BuiltIndex> {
        val modelFile = File(options.modelDir, MODEL_FILE_NAME)
        checkModel(modelFile)
        options.outDir.mkdirs()
        val tokenizer = tokenizers.load(options.modelDir)
        return encoders.open(modelFile).use { session ->
            val builder = PassageIndexBuilder(tokenizer, SequenceEmbedder(session), identity)
            options.versions.map { buildVersion(builder, it) }
        }
    }

    private fun checkModel(modelFile: File) {
        check(modelFile.isFile) { "Model file not found: ${modelFile.path}" }
        val actual = Sha256.hex(Sha256.ofFile(modelFile))
        check(actual == identity.modelSha256) {
            "Model file SHA-256 is $actual, expected ${identity.modelSha256} (adr-012)"
        }
    }

    private fun buildVersion(builder: PassageIndexBuilder, version: String): BuiltIndex {
        val csv = File(options.bibleDir, "$version.csv")
        check(csv.isFile) { "Bible file not found: ${csv.path}" }
        log("$version: embedding")
        val bytes =
            BibleCsvReader(csv.inputStream().buffered(), csv.name).use { reader ->
                builder.build(version, reader.rows()) { done ->
                    if (done % PROGRESS_INTERVAL == 0) log("$version: $done rows")
                }
            }
        val target = File(options.outDir, "$version.vec")
        val rows = writeChecked(bytes, target, version)
        val hash = Sha256.hex(Sha256.ofFile(target))
        File(options.outDir, "${target.name}.sha256").writeText("$hash  ${target.name}\n")
        log("$version: ${target.length()} bytes, $rows rows, SHA-256 $hash")
        return BuiltIndex(version, target, target.length(), hash, rows)
    }

    private fun writeChecked(bytes: ByteArray, target: File, version: String): Int {
        val temp = File(target.parentFile, "${target.name}.tmp")
        temp.writeBytes(bytes)
        val expected = IndexExpectation(identity, PinnedEncoder.DIMENSION, version)
        val loaded = IndexReader.read(
            ByteBuffer.wrap(temp.readBytes()),
            expected,
            verifyPayload = true
        )
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        return loaded.count
    }

    private companion object {
        const val PROGRESS_INTERVAL = 2000
    }
}
