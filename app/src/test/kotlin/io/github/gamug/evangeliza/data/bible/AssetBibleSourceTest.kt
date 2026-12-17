package io.github.gamug.evangeliza.data.bible

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.testing.assetOf
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

private const val FIXTURE = "/bible-assets/bible/rv_1909.csv"

class AssetBibleSourceTest {
    // Read from the file, because git may rewrite its line endings.
    private val content = requireNotNull(javaClass.getResourceAsStream(FIXTURE)).readBytes()
    private val asset = assetOf(content)

    private fun source(manifest: String?): AssetBibleSource {
        val files = mutableMapOf("bible/rv_1909.csv" to content)
        if (manifest != null) files["bible/manifest.properties"] = manifest.toByteArray()
        return AssetBibleSource(
            object : AssetOpener {
                override fun open(path: String): InputStream =
                    ByteArrayInputStream(files[path] ?: throw FileNotFoundException(path))

                override fun list(directory: String): List<String> = files.keys
                    .filter { it.startsWith("$directory/") }
                    .map { it.removePrefix("$directory/") }
            }
        )
    }

    @Test
    fun readsTheListedVersionsAndTheirContent() {
        val source = source(
            "format=1\nrv_1909.bytes=${asset.bytes}\nrv_1909.sha256=${asset.sha256}\n"
        )

        assertEquals(mapOf("rv_1909" to asset), source.manifest())
        assertArrayEquals(content, source.open("rv_1909").use { it.readBytes() })
    }

    @Test
    fun hasNothingWithoutAManifest() {
        assertEquals(emptyMap<String, Any>(), source(null).manifest())
    }

    @Test
    fun rejectsAnUnknownFormat() {
        assertDamaged("format=2\n")
    }

    @Test
    fun rejectsAnIncompleteOrMalformedEntry() {
        assertDamaged("format=1\nrv_1909.bytes=10\n")
        assertDamaged("format=1\nrv_1909.sha256=00\n")
        assertDamaged("format=1\nrv_1909.bytes=ten\nrv_1909.sha256=00\n")
    }

    private fun assertDamaged(manifest: String) {
        val error = assertThrows(DomainException::class.java) { source(manifest).manifest() }

        assertEquals(ErrorCode.DATA_DAMAGED, error.code)
    }
}
