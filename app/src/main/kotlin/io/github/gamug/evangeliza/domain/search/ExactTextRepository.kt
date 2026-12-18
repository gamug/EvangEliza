package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.domain.reading.Verse

/** Domain layer: finds verses whose normalized text holds every given word. */
interface ExactTextRepository {
    /**
     * The verses of [versionCode] that contain every one of [words] as a whole word, in Bible order, at most
     * [limit]. [words] are distinct, normalized and not empty.
     */
    suspend fun findVerses(versionCode: String, words: List<String>, limit: Int): List<Verse>
}
