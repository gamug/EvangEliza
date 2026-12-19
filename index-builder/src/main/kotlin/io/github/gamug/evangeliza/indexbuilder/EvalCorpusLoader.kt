package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvReader
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer

/** Loads the Bible file and the index of one version and wires the two retrievers. */
class EvalCorpusLoader(
    private val paths: EvalPaths,
    private val tokenize: (String) -> IntArray,
    private val embedder: SequenceEmbedder
) {
    /**
     * Throws [IllegalStateException] when a file is missing or the index does not fit the Bible file, and the index
     * reader's exception when the index fails its checks (including the payload hash).
     */
    fun load(version: String): VersionCorpus {
        val csv = File(paths.bibleDir, "$version.csv")
        check(csv.isFile) { "Bible file not found: ${csv.path}" }
        val indexFile = File(paths.indexDir, "$version.vec")
        check(indexFile.isFile) { "Index file not found: ${indexFile.path}" }
        val rows = BibleCsvReader(FileInputStream(csv), csv.path).use { it.rows().toList() }
        val index =
            IndexReader.read(
                ByteBuffer.wrap(indexFile.readBytes()),
                IndexExpectation(PinnedIndexIdentity.V1, PinnedEncoder.DIMENSION, version),
                verifyPayload = true
            )
        val scanner = ExactTextScanner(rows)
        check(index.count == scanner.size) {
            "index and Bible file differ in verse count for $version"
        }
        return VersionCorpus(
            version,
            scanner.verseIds,
            IndexSemanticRetriever(index, tokenize, embedder),
            scanner
        )
    }
}
