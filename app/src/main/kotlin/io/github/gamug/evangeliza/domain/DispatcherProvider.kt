package io.github.gamug.evangeliza.domain

import kotlinx.coroutines.CoroutineDispatcher

/** Domain layer: the only way code obtains coroutine dispatchers, so tests can replace them. */
interface DispatcherProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}
