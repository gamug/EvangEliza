package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.core.index.IndexRejection
import io.github.gamug.evangeliza.core.index.LoadedIndex
import java.io.Closeable

/** Domain layer: the result of loading a part of the engine; a failure never throws. */
sealed interface LoadOutcome<out T> {
    data class Loaded<T>(val value: T) : LoadOutcome<T>

    data class Failed(val reason: UnavailableReason, val rejection: IndexRejection? = null) :
        LoadOutcome<Nothing>
}

/** Domain layer: turns a query into a unit vector of 768 values (adr-020). */
interface QueryEncoder : Closeable {
    suspend fun encode(query: String): FloatArray
}

/** Domain layer: installs and opens the model and the tokenizer. */
interface SearchModelLoader {
    /** [repair] reinstalls the files even when they look fine. */
    suspend fun load(repair: Boolean): LoadOutcome<QueryEncoder>
}

/** Domain layer: installs and opens the index of one Bible version. */
interface SearchIndexLoader {
    suspend fun load(versionCode: String, repair: Boolean): LoadOutcome<LoadedIndex>
}

/** Domain layer: the two loaders the engine needs. */
class SearchLoaders(val model: SearchModelLoader, val index: SearchIndexLoader)
