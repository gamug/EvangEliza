package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.core.index.LoadedIndex
import io.github.gamug.evangeliza.testing.TestIndexes
import kotlinx.coroutines.CompletableDeferred

/** Test helper: an encoder that returns a fixed unit vector. */
class FakeQueryEncoder(private val axis: Int = 0) : QueryEncoder {
    val queries = mutableListOf<String>()
    var closed = false

    override suspend fun encode(query: String): FloatArray {
        queries.add(query)
        return TestIndexes.axis(axis)
    }

    override fun close() {
        closed = true
    }
}

/** Test helper: a model loader whose answer, delay and failure the test controls. */
class FakeModelLoader : SearchModelLoader {
    val repairs = mutableListOf<Boolean>()
    val encoders = mutableListOf<FakeQueryEncoder>()
    var failure: LoadOutcome.Failed? = null
    var crash: Throwable? = null
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun load(repair: Boolean): LoadOutcome<QueryEncoder> {
        repairs.add(repair)
        gate?.await()
        crash?.let { throw it }
        failure?.let { return it }
        return LoadOutcome.Loaded(FakeQueryEncoder().also { encoders.add(it) })
    }
}

/** Test helper: an index loader that records the versions it was asked for. */
class FakeIndexLoader : SearchIndexLoader {
    val calls = mutableListOf<Pair<String, Boolean>>()
    var failure: LoadOutcome.Failed? = null

    override suspend fun load(versionCode: String, repair: Boolean): LoadOutcome<LoadedIndex> {
        calls.add(versionCode to repair)
        return failure ?: LoadOutcome.Loaded(TestIndexes.loaded())
    }
}
