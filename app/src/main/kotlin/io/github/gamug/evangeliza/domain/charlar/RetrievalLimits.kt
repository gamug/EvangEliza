package io.github.gamug.evangeliza.domain.charlar

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The limits of Charlar retrieval and of Buscar en detalle, approved by the user on 2026-12-28 (WI-029). K per query
 * is not here: it is the S-20 setting.
 */
object RetrievalLimits {
    /** Found verses kept after merging every query. */
    const val MAX_PASSAGES = 20

    /** Verses added before and after each found verse, in the same chapter. */
    const val CONTEXT_VERSES = 2

    /**
     * Limit of the tagged verse block, in characters (about 6,000 tokens). It is not strict: the blank lines the
     * request builder puts between separate passages are not counted, so the block can pass it by at most one
     * character for each gap between passages. 20 passages of 5 verses at the measured 139 characters each (mean
     * verse plus tag and line break) come to about 13,900, so overlaps keep the block under it.
     */
    const val MAX_CHARACTERS = 18_000

    /** Verses of a reference written in the question that are always sent. */
    const val MAX_NAMED_VERSES = 20

    /** Fewer different verses than this make Buscar en detalle ask for another round. */
    const val ENOUGH_PASSAGES = 10

    /** The whole run, from the first provider call that can be made (FR-021, FR-049). */
    val RUN_LIMIT: Duration = 60.seconds

    /** The expansion rounds, with their local searches, must end by this time; a running round is dropped. */
    val ROUNDS_DEADLINE: Duration = 40.seconds

    /**
     * What the synthesis request keeps of [RUN_LIMIT] at least. It documents the split: the rounds end by
     * [ROUNDS_DEADLINE], so 60 s minus 40 s is left for the answer. The pipeline does not read it.
     */
    val ANSWER_RESERVE: Duration = 20.seconds

    /** Expansion rounds in one run. */
    const val MAX_ROUNDS = 3

    /** Expanded queries read from one round. */
    const val MAX_QUERIES_PER_ROUND = 3

    /** Expanded query lines longer than this are dropped. */
    const val MAX_QUERY_CHARACTERS = 100
}
