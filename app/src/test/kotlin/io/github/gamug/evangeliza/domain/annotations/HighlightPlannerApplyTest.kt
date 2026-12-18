package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.annotations.HighlightColor.GREEN
import io.github.gamug.evangeliza.domain.annotations.HighlightColor.YELLOW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NOW = 100L

class HighlightPlannerApplyTest {
    private fun apply(
        vararg spans: TextSpan,
        color: HighlightColor = YELLOW,
        existing: List<StoredHighlight> = emptyList()
    ) = HighlightPlanner(PlanInput(TEXTS, emptyMap(), existing, NOW)).apply(spans.toList(), color)

    private fun new(
        start: TextPoint,
        end: TextPoint,
        color: HighlightColor = YELLOW,
        at: Long = NOW
    ) = highlight(0, start, end, color).at(at)

    @Test
    fun aFirstSelectionIsInserted() {
        val changes = apply(span(point(1, 2), point(1, 8)))

        assertEquals(
            HighlightChanges(emptySet(), emptyList(), listOf(new(point(1, 2), point(1, 8)))),
            changes
        )
    }

    @Test
    fun theSameColorThatOverlapsOrTouchesIsMerged() {
        val existing = listOf(
            highlight(1, point(1, 0), point(1, 4)),
            highlight(2, point(1, 6), point(1, 9))
        )

        val changes = apply(span(point(1, 4), point(1, 7)), existing = existing)

        assertEquals(setOf(1L, 2L), changes.deleteIds)
        assertEquals(listOf(new(point(1, 0), point(1, 9))), changes.inserts)
    }

    @Test
    fun runsThatTouchAcrossAVerseBoundaryAreMerged() {
        val existing = listOf(highlight(1, point(1, 2), point(1, len(1))))

        val changes = apply(span(point(2, 0), point(2, 5)), existing = existing)

        assertEquals(setOf(1L), changes.deleteIds)
        assertEquals(listOf(new(point(1, 2), point(2, 5))), changes.inserts)
    }

    @Test
    fun aSelectionUpToTheStartOfAVerseIsStoredAtTheEndOfTheOneBefore() {
        val changes = apply(span(point(1, 2), point(2, 0)))

        assertEquals(listOf(new(point(1, 2), point(1, len(1)))), changes.inserts)
    }

    @Test
    fun aSelectionFromTheEndOfAVerseStartsAtTheNextOne() {
        val changes = apply(span(point(1, len(1)), point(2, 4)))

        assertEquals(listOf(new(point(2, 0), point(2, 4))), changes.inserts)
    }

    @Test
    fun aSelectionWithNoTextChangesNothing() {
        assertTrue(apply(span(point(1, len(1)), point(2, 0))).isEmpty)
    }

    @Test
    fun anotherColorCutsTheRightEnd() {
        val existing = listOf(highlight(1, point(1, 0), point(1, 8), GREEN))

        val changes = apply(span(point(1, 5), point(1, 10)), existing = existing)

        assertEquals(emptySet<Long>(), changes.deleteIds)
        // The remainder keeps its id and times, with a new hash.
        assertEquals(listOf(highlight(1, point(1, 0), point(1, 5), GREEN)), changes.updates)
        assertEquals(listOf(new(point(1, 5), point(1, 10))), changes.inserts)
    }

    @Test
    fun anotherColorCutsTheLeftEnd() {
        val existing = listOf(highlight(1, point(1, 4), point(1, 12), GREEN))

        val changes = apply(span(point(1, 0), point(1, 6)), existing = existing)

        assertEquals(setOf(1L), changes.deleteIds)
        assertEquals(
            listOf(new(point(1, 6), point(1, 12), GREEN, at = 1), new(point(1, 0), point(1, 6))),
            changes.inserts
        )
    }

    @Test
    fun anotherColorSplitsAHighlight() {
        val existing = listOf(highlight(1, point(1, 0), point(3, 4), GREEN))

        val changes = apply(span(point(2, 0), point(2, len(2))), existing = existing)

        assertEquals(listOf(highlight(1, point(1, 0), point(1, len(1)), GREEN)), changes.updates)
        assertEquals(
            listOf(
                new(point(3, 0), point(3, 4), GREEN, at = 1),
                new(point(2, 0), point(2, len(2)))
            ),
            changes.inserts
        )
    }

    @Test
    fun anotherColorThatIsFullyCoveredIsDeleted() {
        val existing = listOf(highlight(1, point(1, 3), point(1, 6), GREEN))

        val changes = apply(span(point(1, 0), point(1, 8)), existing = existing)

        assertEquals(setOf(1L), changes.deleteIds)
        assertEquals(emptyList<StoredHighlight>(), changes.updates)
        assertEquals(listOf(new(point(1, 0), point(1, 8))), changes.inserts)
    }

    @Test
    fun aNoteHighlightIsRecoloredAsAWholeAndNeverCut() {
        val noted = highlight(1, point(1, 0), point(1, 12)).ofNote(5)

        val changes = apply(span(point(1, 4), point(1, 6)), color = GREEN, existing = listOf(noted))

        val recolored =
            noted.copy(draft = noted.draft.copy(color = GREEN), stamps = Stamps(1, NOW))
        assertEquals(listOf(recolored), changes.updates)
        assertEquals(listOf(new(point(1, 4), point(1, 6), GREEN)), changes.inserts)
    }

    @Test
    fun aNoteHighlightOfAnotherVersionIsRecoloredByVerse() {
        val noted = highlight(1, point(2, 0), point(2, 4), version = "rv_1909").ofNote(5)
        val apart = highlight(2, point(3, 0), point(3, 4), version = "rv_1909").ofNote(6)

        val changes =
            apply(span(point(2, 9), point(2, 12)), color = GREEN, existing = listOf(noted, apart))

        assertEquals(listOf(1L), changes.updates.map { it.id })
        assertEquals(GREEN, changes.updates.single().draft.color)
    }

    @Test
    fun aNoteHighlightThatOnlyTouchesKeepsItsColor() {
        val noted = highlight(1, point(1, 0), point(1, 4)).ofNote(5)

        val changes = apply(span(point(1, 4), point(1, 9)), color = GREEN, existing = listOf(noted))

        assertEquals(emptyList<StoredHighlight>(), changes.updates)
    }

    @Test
    fun highlightsOfOtherVersionsAndChangedWordsAreLeftAlone() {
        val other = highlight(1, point(1, 0), point(1, 9), GREEN, version = "rv_1909")
        val stale = highlight(2, point(1, 0), point(1, 9), GREEN).let {
            it.copy(draft = it.draft.copy(exact = it.draft.exact?.copy(textHash = "otra")))
        }

        val changes = apply(span(point(1, 2), point(1, 6)), existing = listOf(other, stale))

        assertEquals(emptySet<Long>(), changes.deleteIds)
        assertEquals(emptyList<StoredHighlight>(), changes.updates)
        assertEquals(listOf(new(point(1, 2), point(1, 6))), changes.inserts)
    }

    @Test
    fun severalSpansInOneCallAreAppliedInOrder() {
        val existing = listOf(highlight(1, point(1, 0), point(3, len(3)), GREEN))

        val changes = apply(
            span(point(1, 0), point(1, len(1))),
            span(point(3, 0), point(3, len(3))),
            existing = existing
        )

        assertEquals(setOf(1L), changes.deleteIds)
        val expected = listOf(
            new(point(1, 0), point(1, len(1))),
            new(point(2, 0), point(2, len(2)), GREEN, at = 1),
            new(point(3, 0), point(3, len(3)))
        )
        assertEquals(expected.toSet(), changes.inserts.toSet())
        assertEquals(3, changes.inserts.size)
    }

    @Test
    fun aLaterSpanMergesWithAnEarlierOne() {
        val changes = apply(span(point(1, 0), point(1, 4)), span(point(1, 4), point(1, 8)))

        assertEquals(listOf(new(point(1, 0), point(1, 8))), changes.inserts)
    }
}
