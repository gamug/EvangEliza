package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.data.bible.AssetOpener
import io.github.gamug.evangeliza.data.search.semantic.BUNDLED_INDEX_CODES
import java.io.StringReader
import java.util.Properties

private const val DIRECTORY = "vectors"
private const val MANIFEST = "manifest.properties"
private const val FORMAT = "1"
private const val INDEX_MAJOR = "1"
private const val URL_SUFFIX = ".url"

/** The only hosts the app downloads from: public Hugging Face datasets (Q22). */
internal const val ALLOWED_URL_PREFIX = "https://huggingface.co/datasets/"

private val SHA256_PATTERN = Regex("^[0-9a-f]{64}$")

/** Data layer: one downloadable index file, as the manifest describes it. */
internal data class VectorEntry(
    val versionCode: String,
    val url: String,
    val bytes: Long,
    val sha256: String
)

/** Data layer: reads `assets/vectors/manifest.properties`, the only source of download addresses (TASK-086). */
internal object VectorManifest {
    /** Keeps only the entries that are complete, hosted on [ALLOWED_URL_PREFIX] and not bundled. */
    fun parse(text: String): Map<String, VectorEntry> {
        val properties = Properties().apply { load(StringReader(text)) }
        if (properties.getProperty("format") != FORMAT) return emptyMap()
        return properties.stringPropertyNames()
            .filter { it.endsWith(URL_SUFFIX) }
            .map { it.removeSuffix(URL_SUFFIX) }
            .distinct()
            .mapNotNull { code -> entryOf(properties, code)?.let { code to it } }
            .toMap()
    }

    /** Empty when the file is missing or its format is unknown. */
    fun read(assets: AssetOpener): Map<String, VectorEntry> {
        if (MANIFEST !in assets.list(DIRECTORY)) return emptyMap()
        return parse(assets.open("$DIRECTORY/$MANIFEST").use { it.readBytes().decodeToString() })
    }

    private fun entryOf(properties: Properties, code: String): VectorEntry? {
        val url = properties.getProperty("$code$URL_SUFFIX").orEmpty()
        val bytes = properties.getProperty("$code.bytes")?.trim()?.toLongOrNull() ?: 0L
        val sha256 = properties.getProperty("$code.sha256").orEmpty().trim()
        val major = properties.getProperty("$code.indexFormat")?.trim()?.substringBefore('.')
        val valid = code !in BUNDLED_INDEX_CODES &&
            url.startsWith(ALLOWED_URL_PREFIX) &&
            bytes > 0 &&
            SHA256_PATTERN.matches(sha256) &&
            major == INDEX_MAJOR
        return if (valid) VectorEntry(code, url.trim(), bytes, sha256) else null
    }
}
