package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordSpan
import io.github.gamug.evangeliza.domain.reading.VersionInfo

/** Domain layer: a passage the reader can open; [verse] is null for a whole chapter. */
data class PassageTarget(val book: Int, val chapter: Int, val verse: Int?)

/** Domain layer: one result card; [marks] are spans of the verbatim [text]. */
data class BuscarItem(
    val id: VerseId,
    val reference: String,
    val text: String,
    val marks: List<WordSpan>,
    val exactMatch: Boolean
)

/** Domain layer (FR-013, FR-016, FR-038): the answer of the Buscar mode, for the version it searched. */
sealed interface BuscarResult {
    val version: VersionInfo

    /** An exact word search; empty [items] means no passages were found. */
    data class Words(
        override val version: VersionInfo,
        val items: List<BuscarItem>,
        val cutOff: Boolean,
        val limit: Int
    ) : BuscarResult

    /** The query had more distinct words than [ExactSearchLimits.MAX_QUERY_WORDS]. */
    data class TooManyWords(override val version: VersionInfo) : BuscarResult

    /** The query is a reference: [open] is where to read it and [items] are its verses. */
    data class Reference(
        override val version: VersionInfo,
        val open: PassageTarget,
        val items: List<BuscarItem>,
        val cutOff: Boolean,
        val limit: Int
    ) : BuscarResult

    /** The query is a reference the version does not hold (book or chapter or verse missing). */
    data class MissingReference(override val version: VersionInfo, val open: PassageTarget) :
        BuscarResult

    /** Reading the version failed. */
    data class Failed(override val version: VersionInfo) : BuscarResult
}
