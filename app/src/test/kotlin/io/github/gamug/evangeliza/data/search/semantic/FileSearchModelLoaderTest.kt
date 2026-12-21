package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.data.embedding.FakeEncoderSession
import io.github.gamug.evangeliza.domain.search.semantic.LoadOutcome
import io.github.gamug.evangeliza.domain.search.semantic.QueryEncoder
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val EMBEDDING_SIZE = 384

/** Test helper: a store over a plain folder, with a canned installation. */
internal class FakeSearchAssetStore(
    override val modelDir: File,
    private val installation: Installation = Installation(fresh = true),
    private val indexDir: File = modelDir
) : SearchAssetStore {
    val repairs = mutableListOf<Boolean>()

    override fun indexFile(name: String): File = File(indexDir, name)

    override suspend fun ensureInstalled(repair: Boolean): Installation {
        repairs.add(repair)
        return installation
    }
}

class FileSearchModelLoaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val session = FakeEncoderSession()
    private var opened: File? = null

    private fun loader(
        store: SearchAssetStore = FakeSearchAssetStore(folder.root),
        openSession: (File) -> EncoderSession = {
            opened = it
            session
        }
    ) = FileSearchModelLoader(store, Dispatchers.Unconfined, Dispatchers.Unconfined, openSession)

    private fun load(loader: FileSearchModelLoader = loader(), repair: Boolean = false) =
        runBlocking { loader.load(repair) }

    private fun assertFailed(reason: UnavailableReason, outcome: LoadOutcome<QueryEncoder>) {
        assertEquals(LoadOutcome.Failed(reason), outcome)
    }

    @Test
    fun opensTheModelFileInTheModelFolder() {
        TinyTokenizerFiles.write(folder.root)

        val outcome = load()

        assertTrue(outcome is LoadOutcome.Loaded)
        assertEquals(File(folder.root, "intfloat-multilingual-e5-small_quantized.onnx"), opened)
    }

    @Test
    fun theEncoderEmbedsAQueryWithTheTokenizer() {
        TinyTokenizerFiles.write(folder.root)
        val encoder = (load() as LoadOutcome.Loaded).value

        val vector = runBlocking { encoder.encode(" a ") }

        assertEquals(EMBEDDING_SIZE, vector.size)
        assertTrue(session.lastTokenCount >= 2)
    }

    @Test
    fun aMissingTokenizerFileMeansTheModelIsMissing() {
        assertFailed(UnavailableReason.MODEL_MISSING, load())
    }

    @Test
    fun aMalformedTokenizerIsDamaged() {
        TinyTokenizerFiles.write(folder.root, tokenizer = "{")

        assertFailed(UnavailableReason.TOKENIZER_DAMAGED, load())
    }

    @Test
    fun aSessionThatCannotOpenMeansTheModelIsDamaged() {
        TinyTokenizerFiles.write(folder.root)

        assertFailed(
            UnavailableReason.MODEL_DAMAGED,
            load(loader(openSession = { error("cannot open") }))
        )
    }

    @Test
    fun aModelWithOtherInputNamesIsDamagedAndItsSessionIsClosed() {
        TinyTokenizerFiles.write(folder.root)
        val wrong = FakeEncoderSession(inputNames = setOf("other"))

        val outcome = load(loader(openSession = { wrong }))

        assertFailed(UnavailableReason.MODEL_DAMAGED, outcome)
        assertTrue(wrong.closed)
    }

    @Test
    fun anInstallFailureIsPassedOnWithoutOpeningAnything() {
        val failure = LoadOutcome.Failed(UnavailableReason.STORAGE_FULL)
        val store = FakeSearchAssetStore(folder.root, Installation(false, modelFailure = failure))

        assertFailed(UnavailableReason.STORAGE_FULL, load(loader(store)))
        assertEquals(null, opened)
    }

    @Test
    fun passesTheRepairFlagToTheInstaller() {
        val store = FakeSearchAssetStore(folder.root)

        load(loader(store), repair = true)

        assertEquals(listOf(true), store.repairs)
    }
}
