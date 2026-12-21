package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuRowsTest {
    private val one = MenuTarget.Verses(setOf(3))

    private fun rows(target: MenuTarget = one, applied: AppliedMarks = AppliedMarks.NONE) =
        menuRowSpecs(target, applied).associateBy { it.id }

    @Test
    fun rowsAreTheSevenFr010LabelsThenCompartir() {
        assertEquals(
            listOf(
                MenuRowId.COPY,
                MenuRowId.BOOKMARK,
                MenuRowId.HIGHLIGHT,
                MenuRowId.NOTE,
                MenuRowId.ASK,
                MenuRowId.RELATED,
                MenuRowId.SERMON,
                MenuRowId.SHARE
            ),
            menuRowSpecs(one, AppliedMarks.NONE).map { it.id }
        )
    }

    @Test
    fun sermonIsDisabledWithItsExplanation() {
        val sermon = rows().getValue(MenuRowId.SERMON)

        assertFalse(sermon.enabled)
        assertEquals(RowSubtitle.LATER, sermon.subtitle)
    }

    @Test
    fun askAndRelatedAreDisabledUntilWired() {
        assertFalse(rows().getValue(MenuRowId.ASK).enabled)
        assertFalse(rows().getValue(MenuRowId.RELATED).enabled)

        val wired = menuRowSpecs(one, AppliedMarks.NONE, askWired = true, relatedWired = true)
            .associateBy { it.id }

        assertTrue(wired.getValue(MenuRowId.ASK).enabled)
        assertTrue(wired.getValue(MenuRowId.RELATED).enabled)
    }

    @Test
    fun relatedAloneEnablesOnlyItsRowAndAskStaysDisabled() {
        val wired = menuRowSpecs(one, AppliedMarks.NONE, relatedWired = true).associateBy { it.id }

        assertTrue(wired.getValue(MenuRowId.RELATED).enabled)
        assertFalse(wired.getValue(MenuRowId.ASK).enabled)
    }

    @Test
    fun noteIsDisabledForANonContiguousSelection() {
        val note = rows(MenuTarget.Verses(setOf(1, 3))).getValue(MenuRowId.NOTE)

        assertFalse(note.enabled)
        assertEquals(RowSubtitle.NOTE_NEEDS_RUN, note.subtitle)
        assertTrue(rows(MenuTarget.Verses(setOf(1, 2))).getValue(MenuRowId.NOTE).enabled)
    }

    @Test
    fun appliedMarksShowTheirSubtitles() {
        val applied = AppliedMarks(
            bookmarked = true,
            color = HighlightColor.PINK,
            anyHighlight = true,
            note = null
        )

        val specs = rows(applied = applied)

        assertEquals(RowSubtitle.BOOKMARKED, specs.getValue(MenuRowId.BOOKMARK).subtitle)
        assertTrue(specs.getValue(MenuRowId.HIGHLIGHT).applied)
        assertEquals(RowSubtitle.COLOR, specs.getValue(MenuRowId.HIGHLIGHT).subtitle)
        assertFalse(specs.getValue(MenuRowId.NOTE).applied)
    }
}
