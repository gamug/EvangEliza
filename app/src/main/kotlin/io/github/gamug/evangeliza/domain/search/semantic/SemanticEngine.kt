package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.index.LoadedIndex
import io.github.gamug.evangeliza.core.search.Int8CosineScan

/** Domain layer: a verse and how close it is to the query (higher is closer). */
data class SemanticHit(val id: VerseId, val score: Float)

/** Domain layer: a loaded encoder and the index of one version; it searches by meaning. */
class SemanticEngine(
    val versionCode: String,
    private val encoder: QueryEncoder,
    private val index: LoadedIndex
) {
    private val scan = Int8CosineScan(index.vectors)

    /** The [k] verses closest to [query], best first. */
    suspend fun search(query: String, k: Int): List<SemanticHit> {
        val vector = encoder.encode(query)
        return scan.search(vector, k).map { SemanticHit(index.verseIdOf(it), it.score) }
    }
}
