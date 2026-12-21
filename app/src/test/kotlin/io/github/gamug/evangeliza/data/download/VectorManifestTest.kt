package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.data.bible.AssetOpener
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SHA = "d49d605ef96aa3f1af3ac8cf460965dd8dc9041e431a3ca2aa687b487044f399"
private const val URL = "https://huggingface.co/datasets/gamug/evangeliza-vectors/resolve/main"

class VectorManifestTest {
    private fun committed(): String {
        var dir: File? = File("").absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").isFile) dir = dir.parentFile
        return File(
            requireNotNull(dir),
            "app/src/main/assets/vectors/manifest.properties"
        ).readText()
    }

    private fun entry(code: String = "rv_1909", extra: Map<String, String> = emptyMap()): String {
        val values = mapOf(
            "url" to "$URL/$code.vec",
            "bytes" to "100",
            "sha256" to SHA,
            "indexFormat" to "1.0"
        ) + extra
        return values.entries.joinToString("\n") { "$code.${it.key}=${it.value}" }
    }

    private fun parse(entry: String, format: String = "1") =
        VectorManifest.parse("format=$format\n$entry\n")

    @Test
    fun theCommittedManifestHoldsTheTwoDownloadableVersions() {
        val entries = VectorManifest.parse(committed())

        assertEquals(setOf("rv_1909", "rv_1858"), entries.keys)
        assertEquals(12_205_312L, entries.getValue("rv_1909").bytes)
        assertEquals(3_137_408L, entries.getValue("rv_1858").bytes)
        entries.values.forEach {
            assertTrue(it.url, it.url.startsWith("https://huggingface.co/datasets/"))
            assertTrue(it.sha256, Regex("^[0-9a-f]{64}$").matches(it.sha256))
        }
    }

    @Test
    fun aGoodEntryIsKept() {
        assertEquals(
            VectorEntry("rv_1909", "$URL/rv_1909.vec", 100, SHA),
            parse(entry()).getValue("rv_1909")
        )
    }

    @Test
    fun anUnknownFormatGivesNothing() {
        assertTrue(parse(entry(), format = "2").isEmpty())
        assertTrue(VectorManifest.parse(entry()).isEmpty())
    }

    @Test
    fun entriesThatBreakARuleAreDropped() {
        val bad = listOf(
            entry(extra = mapOf("url" to "http://huggingface.co/datasets/x/rv_1909.vec")),
            entry(extra = mapOf("url" to "https://example.com/datasets/rv_1909.vec")),
            entry(extra = mapOf("indexFormat" to "2.0")),
            entry(extra = mapOf("sha256" to "D49D")),
            entry(extra = mapOf("bytes" to "0")),
            entry(extra = mapOf("bytes" to "many")),
            entry(code = "rvg_2004")
        )

        bad.forEach { assertTrue(it, parse(it).isEmpty()) }
    }

    @Test
    fun oneBadEntryDoesNotDropTheOthers() {
        val text = entry(extra = mapOf("bytes" to "0")) + "\n" + entry(code = "rv_1858")

        assertEquals(setOf("rv_1858"), parse(text).keys)
    }

    @Test
    fun readGivesNothingWhenTheFileIsMissing() {
        assertTrue(VectorManifest.read(assets(emptyMap())).isEmpty())
    }

    @Test
    fun readParsesTheAssetFile() {
        val text = "format=1\n${entry()}\n"

        assertEquals(
            setOf("rv_1909"),
            VectorManifest.read(assets(mapOf("vectors/manifest.properties" to text))).keys
        )
    }

    private fun assets(files: Map<String, String>) = object : AssetOpener {
        override fun open(path: String): InputStream =
            ByteArrayInputStream(files[path]?.toByteArray() ?: throw FileNotFoundException(path))

        override fun list(directory: String): List<String> =
            files.keys.filter { it.startsWith("$directory/") }.map { it.substringAfterLast('/') }
    }
}
