package io.github.gamug.evangeliza.ui.reader.menu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.text.TextRange
import io.github.gamug.evangeliza.domain.annotations.ChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.ui.reader.ChapterText
import io.github.gamug.evangeliza.ui.reader.ChapterTextExtras
import io.github.gamug.evangeliza.ui.reader.ChapterTextState
import io.github.gamug.evangeliza.ui.reader.SwitchableAnnotations
import io.github.gamug.evangeliza.ui.reader.markPaints
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ChapterMarksTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var store: SwitchableAnnotations
    private val here = markChapterOf("rvg_2004")
    private val there = markChapterOf("rv_1909")
    private val stateHere = ChapterTextState()
    private val stateThere = ChapterTextState()

    @Before
    fun setUp() {
        store = markStore(composeRule)
        // The exact words "Segunda" of verse 2, made in rvg_2004.
        val words = TextSpan("rvg_2004", ChapterRef(1, 2), TextPoint(2, 0), TextPoint(2, 7))
        runBlocking {
            store.annotations.highlights.apply(here, listOf(words), HighlightColor.GREEN)
        }
    }

    @After
    fun tearDown() = store.close()

    private fun marksOf(chapter: Chapter): ChapterAnnotations =
        runBlocking { store.annotations.chapter(chapter) }

    private fun showBoth() {
        val marksHere = marksOf(here)
        val marksThere = marksOf(there)
        composeRule.setContent {
            EvangelizaTheme {
                Column {
                    ChapterText(
                        here.verses,
                        false,
                        state = stateHere,
                        extras = ChapterTextExtras(marks = marksHere)
                    )
                    ChapterText(
                        there.verses,
                        false,
                        state = stateThere,
                        extras = ChapterTextExtras(marks = marksThere)
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun aHighlightShowsInEveryVersion() {
        showBoth()

        composeRule.onAllNodesWithText("Resaltado en verde.", substring = true)
            .assertCountEquals(2)
    }

    @Test
    fun exactWordsPaintOnlyInTheirVersion() {
        showBoth()

        val inHere = checkNotNull(stateHere.paragraph).markPaints(marksOf(here)).single()
        val inThere = checkNotNull(stateThere.paragraph).markPaints(marksOf(there)).single()

        val spanHere = checkNotNull(stateHere.paragraph).verseSpans[1]
        val spanThere = checkNotNull(stateThere.paragraph).verseSpans[1]
        assertEquals(TextRange(spanHere.textStart, spanHere.textStart + 7), inHere.range.range)
        assertEquals(TextRange(spanThere.textStart, spanThere.end), inThere.range.range)
    }
}
