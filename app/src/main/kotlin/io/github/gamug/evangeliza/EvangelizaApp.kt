package io.github.gamug.evangeliza

import android.app.Application

/** Composition root: the Application that owns the single [AppContainer]. */
class EvangelizaApp : Application() {
    val container: AppContainer by lazy { DefaultAppContainer(this) }
}
