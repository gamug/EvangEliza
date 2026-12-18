package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexIdentity
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import java.io.File
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class IndexBuildRunnerTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val session = FakeEncoderSession()
    private val tokenizer = FakeTokenizer()
    private val logLines = ArrayList<String>()

    private lateinit var modelDir: File
    private lateinit var bibleDir: File
    private lateinit var outDir: File
    private lateinit var identity: IndexIdentity

    private fun prepare(modelBytes: ByteArray = "invented model".toByteArray()) {
        modelDir = folder.newFolder("model")
        bibleDir = folder.newFolder("bible")
        outDir = File(folder.root, "out")
        File(modelDir, MODEL_FILE_NAME).writeBytes(modelBytes)
        listOf("rvg_2004", "rv_1858").forEach {
            File(bibleDir, "$it.csv").writeBytes(Excerpt.bytes())
        }
        identity =
            PinnedIndexIdentity.V1.copy(
                modelSha256 = Sha256.hex(Sha256.digest("invented model".toByteArray()))
            )
    }

    private fun runner(versions: List<String> = listOf("rvg_2004", "rv_1858")) = IndexBuildRunner(
        BuildOptions(bibleDir, modelDir, outDir, versions),
        { session },
        { tokenizer },
        identity,
        { logLines += it }
    )

    @Test
    fun buildsEveryVersionIntoTheOutputFolder() {
        prepare()
        val built = runner().run()
        assertEquals(listOf("rvg_2004", "rv_1858"), built.map { it.version })
        for (index in built) {
            assertEquals(Excerpt.ROWS, index.rows)
            assertEquals(index.file.length(), index.size)
            assertEquals(index.file, File(outDir, "${index.version}.vec"))
            assertEquals(Sha256.hex(Sha256.ofFile(index.file)), index.sha256)
        }
    }

    @Test
    fun writtenFilesPassTheFullReaderCheck() {
        prepare()
        val built = runner().run()
        for (index in built) {
            val expected = IndexExpectation(identity, PinnedEncoder.DIMENSION, index.version)
            val loaded = IndexReader.read(
                ByteBuffer.wrap(index.file.readBytes()),
                expected,
                verifyPayload = true
            )
            assertEquals(Excerpt.ROWS, loaded.count)
        }
    }

    @Test
    fun theSidecarHoldsTheFileHashInSha256sumFormat() {
        prepare()
        val index = runner().run().first()
        val sidecar = File(outDir, "rvg_2004.vec.sha256")
        assertEquals("${index.sha256}  rvg_2004.vec\n", sidecar.readText())
    }

    @Test
    fun noTemporaryFileRemains() {
        prepare()
        runner().run()
        assertEquals(
            listOf("rv_1858.vec", "rv_1858.vec.sha256", "rvg_2004.vec", "rvg_2004.vec.sha256"),
            outDir.list().orEmpty().sorted()
        )
    }

    @Test
    fun theSessionIsClosedAfterTheBuild() {
        prepare()
        runner().run()
        assertTrue(session.closed)
    }

    @Test
    fun theLogNamesVersionsAndSizesButNeverVerseText() {
        prepare()
        runner().run()
        val log = logLines.joinToString("\n")
        assertTrue(log.contains("rvg_2004: embedding"))
        assertTrue(log.contains("rv_1858: ") && log.contains("${Excerpt.ROWS} rows"))
        Excerpt.rows().forEach { assertFalse(log.contains(it.text)) }
    }

    @Test
    fun aModelThatIsNotThePinnedOneBuildsNothing() {
        prepare(modelBytes = "another model".toByteArray())
        assertThrows(IllegalStateException::class.java) { runner().run() }
        assertFalse(outDir.exists())
        assertFalse(session.closed)
        assertEquals(0, session.runs)
    }

    @Test
    fun aMissingModelFileFails() {
        prepare()
        File(modelDir, MODEL_FILE_NAME).delete()
        assertThrows(IllegalStateException::class.java) { runner().run() }
    }

    @Test
    fun aMissingBibleFileFails() {
        prepare()
        File(bibleDir, "rv_1858.csv").delete()
        assertThrows(IllegalStateException::class.java) { runner().run() }
        assertTrue(session.closed)
    }

    @Test
    fun anExistingIndexIsReplaced() {
        prepare()
        outDir.mkdirs()
        File(outDir, "rvg_2004.vec").writeText("old")
        val built = runner(listOf("rvg_2004")).run()
        assertEquals(built.single().size, File(outDir, "rvg_2004.vec").length())
    }
}
