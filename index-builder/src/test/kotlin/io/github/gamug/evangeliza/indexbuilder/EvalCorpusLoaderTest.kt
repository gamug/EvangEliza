package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.IndexRejectedException
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EvalCorpusLoaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val tokenizer = FakeTokenizer()

    private fun loader(): EvalCorpusLoader {
        val paths =
            EvalPaths(
                File("queries.tsv"),
                File(folder.root, "bible"),
                File("model"),
                File(folder.root, "indexes"),
                File("report.md")
            )
        return EvalCorpusLoader(paths, tokenizer::encode, SequenceEmbedder(FakeEncoderSession()))
    }

    private fun writeCsv(version: String, bytes: ByteArray = Excerpt.bytes()) {
        File(folder.root, "bible").apply { mkdirs() }.resolve("$version.csv").writeBytes(bytes)
    }

    private fun writeIndex(version: String) {
        val bytes = buildExcerpt(FakeTokenizer(), FakeEncoderSession())
        File(folder.root, "indexes").apply { mkdirs() }.resolve("$version.vec").writeBytes(bytes)
    }

    @Test
    fun loadsTheVersionAndWiresBothRetrievers() {
        writeCsv("rvg_2004")
        writeIndex("rvg_2004")
        val corpus = loader().load("rvg_2004")
        assertEquals("rvg_2004", corpus.version)
        assertEquals(Excerpt.ROWS, corpus.available.size)
        assertEquals(3, corpus.semantic.top("agua viva", 3).size)
        assertEquals(listOf(vid(1, 2, 1)), corpus.exact.matches("mañana", 5))
    }

    @Test
    fun aMissingBibleFileIsNamed() {
        writeIndex("rvg_2004")
        val error = assertThrows(IllegalStateException::class.java) { loader().load("rvg_2004") }
        assertTrue(error.message!!.contains("Bible file not found"))
        assertTrue(error.message!!.contains("rvg_2004.csv"))
    }

    @Test
    fun aMissingIndexFileIsNamed() {
        writeCsv("rvg_2004")
        val error = assertThrows(IllegalStateException::class.java) { loader().load("rvg_2004") }
        assertTrue(error.message!!.contains("Index file not found"))
        assertTrue(error.message!!.contains("rvg_2004.vec"))
    }

    @Test
    fun anIndexOfAnotherVersionIsRejected() {
        writeCsv("rv_1909")
        writeIndex("rv_1909")
        assertThrows(IndexRejectedException::class.java) { loader().load("rv_1909") }
    }

    @Test
    fun anIndexThatDiffersInVerseCountFromTheBibleFileIsRejected() {
        val lines = String(Excerpt.bytes(), Charsets.UTF_8).trimEnd().lines()
        writeCsv("rvg_2004", (lines.dropLast(1).joinToString("\n") + "\n").toByteArray())
        writeIndex("rvg_2004")
        val error = assertThrows(IllegalStateException::class.java) { loader().load("rvg_2004") }
        assertTrue(error.message!!.contains("differ in verse count for rvg_2004"))
    }
}
