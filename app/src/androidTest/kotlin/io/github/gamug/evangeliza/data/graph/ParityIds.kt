package io.github.gamug.evangeliza.data.graph

import android.database.sqlite.SQLiteDatabase
import io.github.gamug.evangeliza.domain.graph.GraphPredicate

/** Thrown when a recorded call cannot be made with the typed API of the store; the case is skipped and counted. */
internal class SkipCase(val reason: SkipReason) : Exception(reason.name)

/** Why a recorded case is skipped. Each reason is part of the documented list that the test asserts. */
internal enum class SkipReason {
    /** The predicate is null: P returns the name-match claims, which the graph keeps in `name_match`. */
    NAME_MATCH_CLAIMS,

    /** An ordinal that is not an integer, or one that P does not clamp and that is outside the range of `Long`. */
    ORDINAL_NOT_A_LONG,

    /** A limit that is not an integer that fits in an `Int`. */
    LIMIT_NOT_AN_INT
}

/**
 * The ids of the fixture graph for the IRIs that P speaks in. A node IRI is rebuilt from its kind and tail with the
 * base IRI (an ontology term is `base + ns# + tail`); a passage IRI is rebuilt from its ordinals as the exporter's
 * `plan.passage_iri` does; a claim id is its position in `claim_order` plus one; a source id is read through its IRI.
 * An IRI that the graph does not hold gets [NOT_FOUND], an id that no row has.
 */
internal class ParityIds(
    private val baseIri: String,
    claimOrder: List<String>,
    fixture: SQLiteDatabase
) {
    private val nodes = HashMap<String, Long>()
    private val byId = HashMap<Long, String>()
    private val claims = claimOrder.withIndex().associate { (index, iri) -> iri to index + 1L }
    private val sources = HashMap<String, Long>()

    init {
        require(claims.size == claimOrder.size) { "a claim IRI is twice in claim_order" }
        fixture.rawQuery("SELECT id, kind, tail FROM node", null).use { cursor ->
            while (cursor.moveToNext()) {
                val kind = cursor.getString(1)
                val tail = cursor.getString(2)
                val iri = if (kind == "term") "${baseIri}ns#$tail" else "${baseIri}id/$kind/$tail"
                add(iri, cursor.getLong(0))
            }
        }
        fixture.rawQuery("SELECT id, from_ordinal, to_ordinal FROM passage", null).use { cursor ->
            while (cursor.moveToNext()) {
                add(passageIri(cursor.getLong(1), cursor.getLong(2)), cursor.getLong(0))
            }
        }
        fixture.rawQuery("SELECT id, iri FROM source", null).use { cursor ->
            while (cursor.moveToNext()) sources[cursor.getString(1)] = cursor.getLong(0)
        }
    }

    private fun add(iri: String, id: Long) {
        check(nodes.put(iri, id) == null) { "two rows rebuild the same IRI" }
        check(byId.put(id, iri) == null) { "two IRIs have the same id" }
    }

    /** The id of a node or a passage. */
    fun node(iri: String): Long = nodes[iri] ?: NOT_FOUND

    /** The id of a claim among the kept claims. */
    fun claim(iri: String): Long = claims[iri] ?: NOT_FOUND

    /** True when the graph keeps this claim (the others were dropped by the exporter). */
    fun keepsClaim(iri: String): Boolean = iri in claims

    fun source(iri: String): Long = sources[iri] ?: NOT_FOUND

    /** The predicate of an IRI `<base>ns#<name>`, by the name of its code (the order of the names is the code). */
    fun predicate(iri: String): GraphPredicate {
        val name = iri.removePrefix("${baseIri}ns#")
        return checkNotNull(
            GraphPredicate.entries.firstOrNull {
                it.name.replaceFirstChar(Char::lowercase) ==
                    name
            }
        ) {
            "no predicate for $name"
        }
    }

    /** The number of node and passage IRIs that were rebuilt. */
    fun size(): Int = nodes.size

    /** The passage IRI of the exporter: one verse, a whole chapter (verse 1 to 999), or a range. */
    private fun passageIri(first: Long, last: Long): String {
        val text =
            when {
                first == last -> reference(first)

                first / VERSE_LIMIT == last / VERSE_LIMIT && first % VERSE_LIMIT == 1L &&
                    last % VERSE_LIMIT == END -> {
                    reference(first).substringBeforeLast('.')
                }

                else -> "${reference(first)}-${reference(last)}"
            }
        return "${baseIri}id/passage/$text"
    }

    private fun reference(ordinal: Long): String =
        "${BOOKS[(ordinal / BOOK_LIMIT).toInt() - 1]}.${ordinal / VERSE_LIMIT % VERSE_LIMIT}.${ordinal % VERSE_LIMIT}"

    companion object {
        const val NOT_FOUND = -1L
        private const val BOOK_LIMIT = 1_000_000L
        private const val VERSE_LIMIT = 1_000L
        private const val END = 999L

        // The order of `graph_export.schema.BOOKS`.
        private val BOOKS =
            listOf(
                "GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO",
                "ECC SNG ISA JER LAM EZK DAN HOS JOL AMO OBA JON MIC NAM HAB ZEP HAG ZEC MAL MAT",
                "MRK LUK JHN ACT ROM 1CO 2CO GAL EPH PHP COL 1TH 2TH 1TI 2TI TIT PHM HEB JAS 1PE",
                "2PE 1JN 2JN 3JN JUD REV"
            ).joinToString(" ").split(" ")
    }
}
