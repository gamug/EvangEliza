package io.github.gamug.evangeliza.data.bible

import android.app.Application
import java.io.InputStream

/** Data layer: the Android asset manager behind [AssetOpener]. */
class ApplicationAssets(private val application: Application) : AssetOpener {
    override fun open(path: String): InputStream = application.assets.open(path)

    override fun list(directory: String): List<String> =
        application.assets.list(directory).orEmpty().toList()
}
