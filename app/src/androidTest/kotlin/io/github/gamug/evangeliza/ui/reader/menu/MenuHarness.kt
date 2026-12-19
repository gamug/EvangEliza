package io.github.gamug.evangeliza.ui.reader.menu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.SpanStyle
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.ui.reader.ChapterText
import io.github.gamug.evangeliza.ui.reader.ChapterTextExtras
import io.github.gamug.evangeliza.ui.reader.ChapterTextState
import io.github.gamug.evangeliza.ui.reader.CopiedNotice
import io.github.gamug.evangeliza.ui.reader.ReaderActions
import io.github.gamug.evangeliza.ui.reader.ReaderNavigation
import io.github.gamug.evangeliza.ui.reader.ReaderProgress
import io.github.gamug.evangeliza.ui.reader.ReaderTextActions
import io.github.gamug.evangeliza.ui.reader.ReaderUiState
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.buildChapterParagraph
import io.github.gamug.evangeliza.ui.reader.versionInfo
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private const val TEXT_NODE = "Versículo 1."

/**
 * The chapter text with the verse menu over it, as the reader builds them, so that a test can
 * tap a verse by its number and read the state of the menu and of the selection.
 */
internal class MenuHarness(private val rule: AndroidComposeTestRule<*, ComponentActivity>) {
    val chapter = Chapter(
        version = versionInfo("rvg_2004"),
        book = bookInfo(1, chapterCount = 3, name = "Libro inventado"),
        number = 2,
        verses = listOf(
            Verse(VerseId(1, 2, 1), "Primera frase falsa."),
            Verse(VerseId(1, 2, 2), "Segunda frase falsa."),
            Verse(VerseId(1, 2, 3), "Tercera frase falsa."),
            Verse(VerseId(1, 2, 4), "Cuarta frase falsa.")
        )
    )
    val textState = ChapterTextState()
    val menu = VerseMenuState()
    val shared = mutableListOf<String>()
    val related = mutableListOf<String>()
    private val paragraph = buildChapterParagraph(chapter.verses, false, SpanStyle()) { "V$it" }

    fun show() {
        val loaded = ReaderUiState.Loaded(chapter, scrollToVerse = null, requestId = 1)
        rule.setContent {
            EvangelizaTheme {
                val snackbar = remember { SnackbarHostState() }
                Box {
                    ChapterText(
                        verses = chapter.verses,
                        dropCap = false,
                        state = textState,
                        extras = ChapterTextExtras(
                            longPress = !menu.isOpen,
                            selectedVerses = (menu.target as? MenuTarget.Verses)?.numbers.orEmpty(),
                            onTapVerse = menu::tapVerse
                        )
                    )
                    VerseMenuHost(loaded, menu, textState, snackbar, actions())
                    CopiedNotice(snackbar, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        rule.waitForIdle()
    }

    fun tapVerse(number: Int) {
        val span = paragraph.verseSpans[number - 1]
        val position = checkNotNull(textState.positionOf(span.textStart + 2))
        rule.onNodeWithText(TEXT_NODE, substring = true).performTouchInput { click(position) }
        rule.waitForIdle()
    }

    fun longPressNumber(number: Int) {
        val position =
            checkNotNull(textState.positionOf(paragraph.verseSpans[number - 1].numberStart))
        rule.onNodeWithText(TEXT_NODE, substring = true).performTouchInput { longClick(position) }
        rule.waitForIdle()
    }

    fun numberStart(number: Int): Int = paragraph.verseSpans[number - 1].numberStart

    fun end(number: Int): Int = paragraph.verseSpans[number - 1].end

    private fun actions() = ReaderActions(
        onPrevious = {},
        onNext = {},
        onRetry = {},
        navigation = ReaderNavigation(onOpenPicker = {}, onOpenReadingSettings = {}),
        progress = ReaderProgress(onScrolledToVerse = {}, onChapterDrawn = {}),
        text = ReaderTextActions(onShareText = { shared += it }, onRelated = { related += it })
    )
}
