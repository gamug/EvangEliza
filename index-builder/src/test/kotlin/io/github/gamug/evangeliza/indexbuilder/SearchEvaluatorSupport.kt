package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId

internal fun vid(book: Int, chapter: Int, verse: Int) = VerseId(book, chapter, verse)

internal fun evalQuery(text: String, vararg expected: VerseId, line: Int = 1) =
    EvalQuery(text, expected.toList(), line)

/**
 * A fake version whose retrievers return fixed lists (cut to the asked size) and record each call.
 * [available] is extended with every id the lists hold.
 */
internal class RecordingCorpus(
    available: Set<VerseId> = emptySet(),
    private val semantic: List<VerseId> = emptyList(),
    private val exact: List<VerseId> = emptyList()
) {
    val semanticCalls = ArrayList<Pair<String, Int>>()
    val exactCalls = ArrayList<Pair<String, Int>>()

    val corpus =
        VersionCorpus(
            "rvg_2004",
            available + semantic + exact,
            { query, n ->
                semanticCalls += query to n
                semantic.take(n)
            },
            { query, limit ->
                exactCalls += query to limit
                exact.take(limit)
            }
        )
}
