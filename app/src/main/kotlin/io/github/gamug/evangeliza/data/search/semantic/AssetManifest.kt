package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.data.bible.AssetOpener
import java.io.StringReader
import java.util.Properties

private const val FORMAT = "1"

/** Data layer: the size and SHA-256 that the build recorded for one bundled file. */
internal data class AssetEntry(val bytes: Long, val sha256: String)

/** Data layer: the `manifest.properties` that the build wrote next to bundled files (adr-016). */
internal class AssetManifest private constructor(
    /** The file as written, so two builds with the same text give the same stamp. */
    val text: String,
    private val properties: Properties
) {
    /** The entry of [fileName] (its name without the extension is the key), or null when it is incomplete. */
    fun entry(fileName: String): AssetEntry? {
        val key = fileName.substringBeforeLast('.')
        val bytes = properties.getProperty("$key.bytes")?.toLongOrNull()
        val sha256 = properties.getProperty("$key.sha256")
        return if (bytes == null || sha256 == null) null else AssetEntry(bytes, sha256)
    }

    companion object {
        private const val FILE_NAME = "manifest.properties"

        /** The manifest in [directory], or null when there is none or its format is unknown. */
        fun read(assets: AssetOpener, directory: String): AssetManifest? {
            if (FILE_NAME !in assets.list(directory)) return null
            val text = assets.open("$directory/$FILE_NAME").use {
                it.readBytes().toString(Charsets.UTF_8)
            }
            val properties = Properties().apply { load(StringReader(text)) }
            return if (properties.getProperty("format") == FORMAT) {
                AssetManifest(text, properties)
            } else {
                null
            }
        }
    }
}
