package io.github.gamug.evangeliza.domain.charlar

import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionTextTest {
    @Test
    fun eachKindOfLineBreakBecomesOneSpace() {
        listOf("\n", "\r\n", "\r", "\u000B", "\u000C", "\u0085", "\u2028", "\u2029").forEach {
            assertEquals("break ${it.map(Char::code)}", "a b", QuestionText.oneLine("a${it}b"))
        }
    }

    @Test
    fun blankLinesAndTheSpacesAroundThemBecomeOneSpace() {
        assertEquals("a b", QuestionText.oneLine("a \n \n\t b"))
    }

    @Test
    fun spacesInsideALineStay() {
        assertEquals("a  b", QuestionText.oneLine("a  b"))
    }

    @Test
    fun onlyLineBreaksGiveAnEmptyText() {
        assertEquals("", QuestionText.oneLine("\n\r\n \u2028"))
    }
}
