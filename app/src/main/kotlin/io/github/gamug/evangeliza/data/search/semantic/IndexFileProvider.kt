package io.github.gamug.evangeliza.data.search.semantic

import java.io.File

/** Codes whose index ships inside the app. */
internal val BUNDLED_INDEX_CODES = setOf("rvg_2004")

/** Data layer: where the index file of a Bible version is, if there is one. */
internal interface IndexFileProvider {
    fun fileFor(versionCode: String): File?
}

/** Data layer: the bundled indexes, installed by [SearchAssetStore]; downloaded ones come with WI-025. */
internal class InstalledIndexFiles(private val store: SearchAssetStore) : IndexFileProvider {
    override fun fileFor(versionCode: String): File? = if (versionCode in BUNDLED_INDEX_CODES) {
        store.indexFile("$versionCode.vec").takeIf { it.isFile }
    } else {
        null
    }
}
