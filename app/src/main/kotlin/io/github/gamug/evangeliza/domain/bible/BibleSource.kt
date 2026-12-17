package io.github.gamug.evangeliza.domain.bible

import java.io.InputStream

/** Domain layer: what the build recorded about one bundled file. */
data class BundledAsset(val bytes: Long, val sha256: String)

/** Domain layer: the Bible files that are bundled with the app. */
interface BibleSource {
    /** The bundled files by version code; a version that is not listed was not bundled. */
    fun manifest(): Map<String, BundledAsset>

    /** The content of a listed version. The caller closes it. */
    fun open(code: String): InputStream
}
