package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.ErrorCode

/** Domain layer: how a write of a bookmark, highlight or note ended. */
sealed interface SaveResult<out T> {
    data class Saved<T>(val value: T) : SaveResult<T>

    data class SaveFailed(val code: ErrorCode) : SaveResult<Nothing>
}
