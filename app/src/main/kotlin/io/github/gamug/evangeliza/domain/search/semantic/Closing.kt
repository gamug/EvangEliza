package io.github.gamug.evangeliza.domain.search.semantic

import java.io.Closeable

/** Closes [this] and ignores a failure: the caller has nothing left to do with a resource it is dropping. */
internal fun Closeable.closeQuietly() {
    try {
        close()
    } catch (_: Exception) {
        // Nothing to recover: the resource is being dropped.
    }
}
