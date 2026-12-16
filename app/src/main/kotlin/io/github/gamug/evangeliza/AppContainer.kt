package io.github.gamug.evangeliza

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DispatcherProvider

/** Composition root: exposes only domain types to the rest of the app. */
interface AppContainer {
    val dispatchers: DispatcherProvider
    val logger: AppLogger
}
