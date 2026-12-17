package io.github.gamug.evangeliza.data.bible

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.BibleSource
import io.github.gamug.evangeliza.domain.bible.BundledAsset
import io.github.gamug.evangeliza.domain.bible.BundledVersions
import java.io.InputStream
import java.util.Properties

private const val DIRECTORY = "bible"
private const val MANIFEST = "manifest.properties"
private const val FORMAT = "1"

/** Data layer: the two asset calls the source needs, so tests can replace the Android asset manager. */
interface AssetOpener {
    fun open(path: String): InputStream

    fun list(directory: String): List<String>
}

/** Data layer: reads the files and the manifest that the build wrote to `assets/bible/` (adr-016). */
class AssetBibleSource(private val assets: AssetOpener) : BibleSource {
    override fun manifest(): Map<String, BundledAsset> {
        if (MANIFEST !in assets.list(DIRECTORY)) return emptyMap()
        val properties = Properties()
        assets.open("$DIRECTORY/$MANIFEST").use(properties::load)
        if (properties.getProperty("format") != FORMAT) damaged("unknown manifest format")
        return BundledVersions.all
            .mapNotNull { version -> assetOf(properties, version.code)?.let { version.code to it } }
            .toMap()
    }

    override fun open(code: String): InputStream = assets.open("$DIRECTORY/$code.csv")

    private fun assetOf(properties: Properties, code: String): BundledAsset? {
        val bytes = properties.getProperty("$code.bytes")
        val sha256 = properties.getProperty("$code.sha256")
        if (bytes == null && sha256 == null) return null
        val size = bytes?.toLongOrNull()
        if (size == null || sha256 == null) damaged("incomplete manifest entry: $code")
        return BundledAsset(size, sha256)
    }

    private fun damaged(reason: String): Nothing =
        throw DomainException(ErrorCode.DATA_DAMAGED, reason)
}
