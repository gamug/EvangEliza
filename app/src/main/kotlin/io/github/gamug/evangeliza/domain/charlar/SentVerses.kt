package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse

/** Domain layer: the tag that marks a verse in a request and in an answer (adr-008), such as `[v:49-2-8]`. */
object VerseTag {
    fun of(id: VerseId): String = "[v:$id]"
}

/**
 * Domain layer: every verse sent to a provider, context verses included, in Bible order. They are the only verses an
 * answer may cite, and their text is the text of version [versionCode].
 */
data class SentVerses(val versionCode: String, val verses: List<Verse>) {
    private val textById: Map<VerseId, String> by lazy { verses.associate { it.id to it.text } }

    operator fun contains(id: VerseId): Boolean = id in textById

    /** The text sent for [id], or null when that verse was not sent. */
    fun textOf(id: VerseId): String? = textById[id]
}

/** Domain layer: the verses found for one query. */
sealed interface QueryVerses {
    /** [ids] are the verses found, best first; empty when the query matched nothing. */
    data class Found(val ids: List<VerseId>) : QueryVerses

    /** The search cannot run, or failed. */
    data object Unavailable : QueryVerses
}
