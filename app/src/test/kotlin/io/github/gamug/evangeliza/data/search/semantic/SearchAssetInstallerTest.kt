package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.index.IndexRejection
import io.github.gamug.evangeliza.data.search.semantic.FakeSearchAssets.Companion.INDEX
import io.github.gamug.evangeliza.data.search.semantic.FakeSearchAssets.Companion.INDEX_FILE
import io.github.gamug.evangeliza.data.search.semantic.FakeSearchAssets.Companion.MODEL
import io.github.gamug.evangeliza.data.search.semantic.FakeSearchAssets.Companion.ONNX
import io.github.gamug.evangeliza.data.search.semantic.FakeSearchAssets.Companion.ONNX_SHA256
import io.github.gamug.evangeliza.domain.search.semantic.LoadOutcome
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val ROOMY = 1L shl 40

class SearchAssetInstallerTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val assets = FakeSearchAssets.complete()
    private var freeSpace: (File) -> Long = { ROOMY }

    private fun installer(modelSha256: String = ONNX_SHA256) = SearchAssetInstaller(
        assets,
        folder.root,
        { freeSpace(it) },
        RecordingAppLogger(),
        modelSha256
    )

    private fun install(
        repair: Boolean = false,
        installer: SearchAssetInstaller = installer()
    ): Installation = runBlocking { installer.ensureInstalled(repair) }

    private fun searchFile(path: String) = File(folder.root, "search/$path")

    private fun assertNoPartFiles() {
        val parts = folder.root.walkTopDown().filter { it.name.endsWith(".part") }.toList()
        assertEquals(emptyList<File>(), parts)
    }

    @Test
    fun aFreshInstallCopiesEverythingAndWritesTheStampLast() {
        val result = install()

        assertEquals(Installation(fresh = true), result)
        assertArrayEquals("onnx".toByteArray(), searchFile("model/$ONNX").readBytes())
        assertArrayEquals("index".toByteArray(), searchFile("index/$INDEX_FILE").readBytes())
        assertEquals(
            assets.text("$MODEL/manifest.properties") + assets.text("$INDEX/manifest.properties"),
            searchFile("installed.properties").readText()
        )
        assertNoPartFiles()
    }

    @Test
    fun aSecondProcessCopiesNothing() {
        install()
        val opens = assets.opens

        val result = install()

        assertEquals(Installation(fresh = false), result)
        assertEquals(opens, assets.opens)
    }

    @Test
    fun theSameInstallerAnswersFromMemory() {
        val installer = installer()
        install(installer = installer)
        val opens = assets.opens

        val again = install(installer = installer)

        assertEquals(Installation(fresh = true), again)
        assertEquals(opens, assets.opens)
    }

    @Test
    fun aChangedManifestCopiesAgain() {
        install()
        assets.put(MODEL, "config.json", "changed".toByteArray())
        val opens = assets.opens

        val result = install()

        assertTrue(result.fresh)
        assertTrue(assets.opens > opens)
        assertEquals("changed", searchFile("model/config.json").readText())
    }

    @Test
    fun repairCopiesEvenWhenEverythingLooksFine() {
        val installer = installer()
        install(installer = installer)
        val opens = assets.opens

        val result = install(repair = true, installer = installer)

        assertTrue(result.fresh)
        assertEquals(opens * 2, assets.opens)
    }

    @Test
    fun aMissingFileUnderTheStampIsCopiedAgain() {
        install()
        searchFile("index/$INDEX_FILE").delete()

        val result = install()

        assertTrue(result.fresh)
        assertTrue(searchFile("index/$INDEX_FILE").isFile)
    }

    @Test
    fun noModelManifestMeansTheModelIsMissing() {
        assets.files.keys.removeAll { it.startsWith("$MODEL/") }

        val result = install()

        assertEquals(LoadOutcome.Failed(UnavailableReason.MODEL_MISSING), result.modelFailure)
        assertEquals(0, assets.opens)
    }

    @Test
    fun aMissingTokenizerEntryMeansTheModelIsMissing() {
        assets.files.remove("$MODEL/tokenizer_config.json")
        assets.writeManifest(MODEL)

        assertEquals(
            LoadOutcome.Failed(UnavailableReason.MODEL_MISSING),
            install().modelFailure
        )
    }

    @Test
    fun anUnknownManifestFormatMeansTheModelIsMissing() {
        assets.files["$MODEL/manifest.properties"] = "format=9\n".toByteArray()

        assertEquals(
            LoadOutcome.Failed(UnavailableReason.MODEL_MISSING),
            install().modelFailure
        )
    }

    @Test
    fun aModelThatIsNotThePinnedOneIsDamagedAndNothingIsCopied() {
        val result = install(installer = installer(modelSha256 = "0".repeat(64)))

        assertEquals(LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED), result.modelFailure)
        assertEquals(0, assets.opens)
        assertFalse(searchFile("model").exists())
    }

    private fun assertEarlierInstallRemoved() {
        assertFalse(searchFile("model").exists())
        assertFalse(searchFile("index").exists())
        assertFalse(searchFile("installed.properties").exists())
    }

    @Test
    fun anInstallOfTheOldSmallModelIsReplacedByTheBundledFiles() {
        val legacy = searchFile("model/intfloat-multilingual-e5-small_quantized.onnx")
        requireNotNull(legacy.parentFile).mkdirs()
        legacy.writeText("old model")
        searchFile("installed.properties")
            .writeText("format=1\nintfloat-multilingual-e5-small_quantized.bytes=9\n")

        val result = install()

        assertEquals(Installation(fresh = true), result)
        assertFalse(legacy.exists())
        assertArrayEquals("onnx".toByteArray(), searchFile("model/$ONNX").readBytes())
    }

    @Test
    fun aBuildWithoutTheModelRemovesAnEarlierInstall() {
        install()
        assets.files.keys.removeAll { it.startsWith("$MODEL/") }

        val result = install()

        assertEquals(LoadOutcome.Failed(UnavailableReason.MODEL_MISSING), result.modelFailure)
        assertEarlierInstallRemoved()
    }

    @Test
    fun aBuildWithAnotherModelRemovesAnEarlierInstall() {
        install()

        val result = install(installer = installer(modelSha256 = "0".repeat(64)))

        assertEquals(LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED), result.modelFailure)
        assertEarlierInstallRemoved()
    }

    @Test
    fun tokenizerBytesThatDifferFromTheManifestAreDamaged() {
        assets.files["$MODEL/tokenizer.json"] = "tampered".toByteArray()

        val result = install()

        assertEquals(
            LoadOutcome.Failed(UnavailableReason.TOKENIZER_DAMAGED),
            result.modelFailure
        )
        assertFalse(result.fresh)
        assertFalse(searchFile("installed.properties").exists())
        assertFalse(searchFile("model").exists())
        assertNoPartFiles()
    }

    @Test
    fun modelBytesThatDifferFromTheManifestAreDamaged() {
        assets.files["$MODEL/$ONNX"] = "tampered".toByteArray()

        assertEquals(
            LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED),
            install().modelFailure
        )
        assertNoPartFiles()
    }

    @Test
    fun indexBytesThatDifferFromTheManifestAreRejectedButTheModelStays() {
        assets.files["$INDEX/$INDEX_FILE"] = "tampered".toByteArray()

        val result = install()

        assertNull(result.modelFailure)
        assertEquals(
            LoadOutcome.Failed(
                UnavailableReason.INDEX_REJECTED,
                IndexRejection.PAYLOAD_HASH_MISMATCH
            ),
            result.indexFailure
        )
        assertTrue(searchFile("model/$ONNX").isFile)
        assertFalse(searchFile("index/$INDEX_FILE").exists())
        assertNoPartFiles()
    }

    @Test
    fun noBundledIndexMeansTheIndexIsMissingButTheModelInstalls() {
        assets.files.keys.removeAll { it.startsWith("$INDEX/") }

        val result = install()

        assertNull(result.modelFailure)
        assertEquals(LoadOutcome.Failed(UnavailableReason.INDEX_MISSING), result.indexFailure)
        assertTrue(searchFile("model/$ONNX").isFile)
    }

    @Test
    fun notEnoughFreeSpaceCopiesNothing() {
        freeSpace = { 0L }

        val result = install()

        val full = LoadOutcome.Failed(UnavailableReason.STORAGE_FULL)
        assertEquals(Installation(fresh = false, modelFailure = full, indexFailure = full), result)
        assertEquals(0, assets.opens)
    }

    @Test
    fun anIoErrorWithRoomLeftIsUnknown() {
        assets.failReadsOf = "$MODEL/tokenizer.json"

        val result = install()

        val unknown = LoadOutcome.Failed(UnavailableReason.UNKNOWN)
        assertEquals(unknown, result.modelFailure)
        assertEquals(unknown, result.indexFailure)
        assertNoPartFiles()
        assertFalse(searchFile("installed.properties").exists())
    }

    @Test
    fun anIoErrorWhenTheDiskFillsUpIsStorageFull() {
        var calls = 0
        freeSpace = { if (calls++ == 0) ROOMY else 0L }
        assets.failReadsOf = "$MODEL/tokenizer.json"

        val result = install()

        assertEquals(LoadOutcome.Failed(UnavailableReason.STORAGE_FULL), result.modelFailure)
        assertNoPartFiles()
    }

    @Test
    fun aFailedInstallIsKeptUntilARepair() {
        val installer = installer()
        freeSpace = { 0L }
        val full = LoadOutcome.Failed(UnavailableReason.STORAGE_FULL)
        assertEquals(
            Installation(fresh = false, modelFailure = full, indexFailure = full),
            install(installer = installer)
        )
        freeSpace = { ROOMY }

        val kept = install(installer = installer)
        val repaired = install(repair = true, installer = installer)

        assertEquals(Installation(fresh = false, modelFailure = full, indexFailure = full), kept)
        assertEquals(Installation(fresh = true), repaired)
    }
}
