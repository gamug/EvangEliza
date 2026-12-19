package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.index.IndexRejection
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.domain.search.semantic.LoadOutcome
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import io.github.gamug.evangeliza.testing.TestIndexes
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val HEADER_ONLY = 100

class FileSearchIndexLoaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val files = mutableMapOf<String, File>()
    private val provider = object : IndexFileProvider {
        override fun fileFor(versionCode: String): File? = files[versionCode]
    }

    private fun fileOf(bytes: ByteArray): File = folder.newFile().apply { writeBytes(bytes) }

    private fun load(
        code: String = TestIndexes.BUNDLED,
        installation: Installation = Installation(fresh = true)
    ) = runBlocking {
        val store = FakeSearchAssetStore(folder.root, installation)
        FileSearchIndexLoader(store, provider, Dispatchers.Unconfined).load(code, repair = false)
    }

    private fun assertRejected(rejection: IndexRejection, outcome: LoadOutcome<*>) {
        assertEquals(
            LoadOutcome.Failed(UnavailableReason.INDEX_REJECTED, rejection),
            outcome
        )
    }

    @Test
    fun loadsAValidIndex() {
        files[TestIndexes.BUNDLED] = fileOf(TestIndexes.bytes())

        val outcome = load()

        val index = (outcome as LoadOutcome.Loaded).value
        assertEquals(TestIndexes.verseIds.size, index.count)
        assertEquals(TestIndexes.verseIds[2], index.verseIdOf(2))
    }

    @Test
    fun aMissingBundledIndexIsMissing() {
        assertEquals(
            LoadOutcome.Failed(UnavailableReason.INDEX_MISSING),
            load()
        )
    }

    @Test
    fun anIndexThatIsNotBundledAndNotDownloadedIsNotInstalled() {
        assertEquals(
            LoadOutcome.Failed(UnavailableReason.INDEX_NOT_INSTALLED),
            load("rv_1909")
        )
    }

    @Test
    fun aDownloadedIndexIsFoundThroughTheInstalledFiles() = runBlocking {
        val downloads = folder.newFolder("vectors")
        File(downloads, "rv_1909.vec").writeBytes(TestIndexes.bytes(bibleVersion = "rv_1909"))
        val store = FakeSearchAssetStore(folder.root, Installation(fresh = false))
        val loader = FileSearchIndexLoader(
            store,
            InstalledIndexFiles(store) { File(downloads, "$it.vec") },
            Dispatchers.Unconfined
        )

        val loaded = loader.load("rv_1909", repair = false)
        val missing = loader.load("rv_1858", repair = false)

        assertEquals(TestIndexes.verseIds.size, (loaded as LoadOutcome.Loaded).value.count)
        assertEquals(LoadOutcome.Failed(UnavailableReason.INDEX_NOT_INSTALLED), missing)
    }

    @Test
    fun aFailureOfTheBundledIndexInstallIsPassedOn() {
        val failure = LoadOutcome.Failed(
            UnavailableReason.INDEX_REJECTED,
            IndexRejection.PAYLOAD_HASH_MISMATCH
        )

        assertEquals(load(installation = Installation(true, indexFailure = failure)), failure)
    }

    @Test
    fun aTruncatedFileIsRejected() {
        files[TestIndexes.BUNDLED] = fileOf(TestIndexes.bytes().copyOf(HEADER_ONLY))

        assertRejected(IndexRejection.TRUNCATED, load())
    }

    @Test
    fun aDamagedMagicIsRejected() {
        val bytes = TestIndexes.bytes()
        bytes[0] = (bytes[0].toInt() xor 0xFF).toByte()
        files[TestIndexes.BUNDLED] = fileOf(bytes)

        assertRejected(IndexRejection.BAD_MAGIC, load())
    }

    @Test
    fun anIndexOfAnotherVersionIsRejected() {
        files[TestIndexes.BUNDLED] = fileOf(TestIndexes.bytes(bibleVersion = "rv_1909"))

        assertRejected(IndexRejection.BIBLE_VERSION_MISMATCH, load())
    }

    @Test
    fun anIndexOfAnotherModelIsRejected() {
        val other = PinnedIndexIdentity.V1.copy(modelId = "another-model")
        files[TestIndexes.BUNDLED] = fileOf(TestIndexes.bytes(identity = other))

        assertRejected(IndexRejection.MODEL_MISMATCH, load())
    }

    @Test
    fun aChangedPayloadIsRejectedRightAfterACopyOnly() {
        val bytes = TestIndexes.bytes()
        val last = bytes.lastIndex
        bytes[last] = (bytes[last].toInt() xor 1).toByte()
        files[TestIndexes.BUNDLED] = fileOf(bytes)

        assertRejected(IndexRejection.PAYLOAD_HASH_MISMATCH, load())
        assertTrue(load(installation = Installation(fresh = false)) is LoadOutcome.Loaded)
    }
}
