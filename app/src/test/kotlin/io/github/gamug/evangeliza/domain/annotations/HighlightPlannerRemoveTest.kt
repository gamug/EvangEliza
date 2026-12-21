package io.github.gamug.evangeliza.domain.annotations

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val OTHER = "rv_1909"

class HighlightPlannerRemoveTest {
    private fun remove(
        existing: List<StoredHighlight>,
        vararg spans: TextSpan,
        others: Map<String, Map<Int, String>> = mapOf(OTHER to TEXTS)
    ) = HighlightPlanner(PlanInput(TEXTS, others, existing, now = 100)).remove(spans.toList())

    private val secondVerse = span(point(2, 0), point(2, len(2)))

    @Test
    fun anOwnHighlightIsCutAtTheCharacters() {
        val old = highlight(5, point(1, 0), point(1, 20))

        val changes = remove(listOf(old), span(point(1, 4), point(1, 8)))

        assertEquals(words(point(1, 0), point(1, 4)), changes.updates.single().draft.exact)
        val right = changes.inserts.single()
        assertEquals(words(point(1, 8), point(1, 20)), right.draft.exact)
        assertEquals(old.stamps, right.stamps)
        assertTrue(changes.deleteIds.isEmpty())
    }

    @Test
    fun aHighlightOfANoteIsDeletedWhole() {
        val noted = highlight(5, point(1, 0), point(2, 8)).ofNote(3)

        val changes = remove(listOf(noted), span(point(1, 4), point(1, 8)))

        assertEquals(setOf(5L), changes.deleteIds)
        assertTrue(changes.updates.isEmpty() && changes.inserts.isEmpty())
    }

    @Test
    fun aHighlightOfANoteThatTheWordsMissIsKept() {
        val noted = highlight(5, point(1, 10), point(1, 20)).ofNote(3)

        assertTrue(remove(listOf(noted), span(point(1, 0), point(1, 4))).isEmpty)
    }

    @Test
    fun anotherVersionLosesOnlyTheSelectedVerses() {
        val old = highlight(5, point(1, 4), point(3, 8), version = OTHER)

        val changes = remove(listOf(old), secondVerse)

        assertEquals(
            words(point(1, 4), point(1, len(1)), OTHER),
            changes.updates.single().draft.exact
        )
        assertEquals(range(1), changes.updates.single().draft.verses)
        val right = changes.inserts.single()
        assertEquals(words(point(3, 0), point(3, 8), OTHER), right.draft.exact)
        assertEquals(old.stamps, right.stamps)
    }

    @Test
    fun aHighlightCoveredByTheSelectedVersesIsDeleted() {
        val old = highlight(5, point(2, 4), point(2, 8), version = OTHER)

        assertEquals(setOf(5L), remove(listOf(old), secondVerse).deleteIds)
    }

    @Test
    fun missingTextsLeaveWholeVerses() {
        val old = highlight(5, point(1, 4), point(3, 8), version = OTHER)

        val changes = remove(listOf(old), secondVerse, others = emptyMap())

        val left = changes.updates.single().draft
        assertEquals(range(1), left.verses)
        assertNull(left.exact)
        assertNull(changes.inserts.single().draft.exact)
        assertEquals(range(3), changes.inserts.single().draft.verses)
    }

    @Test
    fun aStaleOwnHighlightIsCutAtTheVerses() {
        val fresh = highlight(5, point(1, 4), point(2, 8))
        val exact = requireNotNull(fresh.draft.exact).copy(textHash = "stale")
        val stale = fresh.copy(draft = fresh.draft.copy(exact = exact))

        val changes = remove(listOf(stale), secondVerse)

        val left = changes.updates.single().draft
        assertEquals(range(1), left.verses)
        assertNull(left.exact)
    }

    @Test
    fun aSelectionThatOnlyTouchesAVerseLeavesItAlone() {
        val old = highlight(5, point(1, 4), point(1, 8), version = OTHER)

        assertTrue(remove(listOf(old), span(point(1, len(1)), point(2, 4))).isEmpty)
    }

    @Test
    fun severalSpansAreRemovedInOrder() {
        val old = highlight(5, point(1, 0), point(3, len(3)), version = OTHER)

        val changes = remove(
            listOf(old),
            span(point(1, 0), point(1, len(1))),
            span(point(3, 0), point(3, len(3)))
        )

        // Nothing is left before the first cut, so what follows it is a new row.
        assertEquals(setOf(5L), changes.deleteIds)
        assertEquals(
            words(point(2, 0), point(2, len(2)), OTHER),
            changes.inserts.single().draft.exact
        )
        assertTrue(changes.updates.isEmpty())
    }
}
