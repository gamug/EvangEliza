package io.github.gamug.evangeliza

import io.github.gamug.evangeliza.data.AndroidLogSink
import io.github.gamug.evangeliza.data.DefaultDispatcherProvider
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DispatcherProvider
import io.github.gamug.evangeliza.domain.RedactingLogger

/** Composition root: the only place that wires data implementations to domain interfaces. */
class DefaultAppContainer : AppContainer {
    override val dispatchers: DispatcherProvider = DefaultDispatcherProvider()
    override val logger: AppLogger = RedactingLogger(AndroidLogSink())
}
