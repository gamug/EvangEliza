package io.github.gamug.evangeliza.ui.reader.menu

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.SpanStyle
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.ui.reader.ChapterText
import io.github.gamug.evangeliza.ui.reader.ChapterTextExtras
import io.github.gamug.evangeliza.ui.reader.ChapterTextState
import io.github.gamug.evangeliza.ui.reader.CopiedNotice
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.FakeVersion
import io.github.gamug.evangeliza.ui.reader.MarkActions
import io.github.gamug.evangeliza.ui.reader.ReaderActions
import io.github.gamug.evangeliza.ui.reader.ReaderNavigation
import io.github.gamug.evangeliza.ui.reader.ReaderProgress
import io.github.gamug.evangeliza.ui.reader.ReaderTextActions
import io.github.gamug.evangeliza.ui.reader.ReaderUiState
import io.github.gamug.evangeliza.ui.reader.SwitchableAnnotations
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.buildChapterParagraph
import io.github.gamug.evangeliza.ui.reader.versionInfo
import io.github.gamug.evangeliza.ui.reader.withMarks
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.runBlocking

private const val BACK_SETTLE_MILLIS = 500L
private const val TEXT_NODE = "Versículo 1."

/** The invented verses of the tests; each is a different sentence. */
internal val MARK_TEXTS = listOf(
    "Primera frase falsa.",
    "Segunda frase falsa.",
    "Tercera frase falsa.",
    "Cuarta frase falsa."
)

internal fun markChapterOf(code: String): Chapter = Chapter(
    version = versionInfo(code),
    book = bookInfo(1, chapterCount = 3, name = "Libro inventado"),
    number = 2,
    verses = MARK_TEXTS.mapIndexed { index, text -> Verse(VerseId(1, 2, index + 1), text) }
)

/** The words of verse [verse] in full, as the span of a note or a highlight. */
internal fun Chapter.wholeVerse(verse: Int): TextSpan {
    val length = verses[verse - 1].text.length
    return TextSpan(version.code, ChapterRef(1, 2), TextPoint(verse, 0), TextPoint(verse, length))
}

/** The store of the tests: two versions with the same verses, and the annotations over them. */
internal fun markStore(rule: AndroidComposeTestRule<*, ComponentActivity>): SwitchableAnnotations {
    val versions = listOf("rvg_2004", "rv_1909").map { code ->
        FakeVersion(
            versionInfo(code),
            listOf(bookInfo(1, chapterCount = 3, name = "Libro inventado")),
            mapOf(ChapterRef(1, 2) to markChapterOf(code).verses)
        )
    }
    return SwitchableAnnotations(rule.activity, FakeReadingRepository(*versions.toTypedArray()))
}

/**
 * The chapter text with the verse menu over it and the real marks of the reader behind it: the
 * view model loads the marks and runs the writes, as the reader screen wires them.
 */
internal class MarksHarness(
    private val rule: AndroidComposeTestRule<*, ComponentActivity>,
    private val store: SwitchableAnnotations
) {
    val chapter = markChapterOf("rvg_2004")
    val textState = ChapterTextState()
    val menu = VerseMenuState()
    val model = ChapterMarksViewModel(store.annotations)
    private val paragraph = buildChapterParagraph(chapter.verses, false, SpanStyle()) { "V$it" }

    // The seeds go in before show(), so that the first load of the marks reads them.
    fun seedNote(verse: Int, body: String = "Nota inventada") {
        runBlocking { store.annotations.notes.add(chapter, chapter.wholeVerse(verse), body) }
    }

    fun seedBookmark(verse: Int) {
        runBlocking { store.annotations.bookmarks.add(listOf(VerseId(1, 2, verse))) }
    }

    fun seedHighlight(verse: Int, color: HighlightColor) {
        runBlocking {
            store.annotations.highlights.apply(chapter, listOf(chapter.wholeVerse(verse)), color)
        }
    }

    fun show() {
        rule.setContent {
            EvangelizaTheme {
                val shown by model.marks.collectAsState()
                LaunchedEffect(Unit) { model.show(chapter) }
                val state = ReaderUiState.Loaded(chapter, null, requestId = 1).withMarks(shown)
                val loaded = state as ReaderUiState.Loaded
                val snackbar = remember { SnackbarHostState() }
                Box {
                    ChapterText(
                        verses = chapter.verses,
                        dropCap = false,
                        state = textState,
                        extras = ChapterTextExtras(
                            longPress = !menu.isOpen,
                            selectedVerses = (menu.target as? MenuTarget.Verses)?.numbers.orEmpty(),
                            onTapVerse = menu::tapVerse,
                            marks = loaded.marks
                        )
                    )
                    VerseMenuHost(loaded, menu, textState, snackbar, remember { actions() })
                    if (!menu.isOpen) CopiedNotice(snackbar, Modifier.align(Alignment.BottomCenter))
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

    /** The text TalkBack reads for the chapter. */
    fun spoken(): String =
        rule.onNodeWithText(TEXT_NODE, substring = true).fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.Text)
            ?.joinToString(" ") { it.text }.orEmpty()

    /** The Quitar of the removal dialog; the strip has a Quitar caption too. */
    fun confirmRemoval() {
        val inDialog = hasText("Quitar") and hasAnyAncestor(hasTestTag(REMOVE_DIALOG_TAG))
        rule.onNode(inDialog).performClick()
    }

    /**
     * Back, as the system sends it to the focused window. While the keyboard is up the first back
     * only hides it, so a second one follows when nothing shows with [tag].
     */
    fun pressBackUntil(tag: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        repeat(2) {
            if (rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) {
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                rule.waitForIdle()
                Thread.sleep(BACK_SETTLE_MILLIS)
                rule.waitForIdle()
            }
        }
    }

    private fun actions() = ReaderActions(
        onPrevious = {},
        onNext = {},
        onRetry = {},
        navigation = ReaderNavigation(onOpenPicker = {}, onOpenReadingSettings = {}),
        progress = ReaderProgress(onScrolledToVerse = {}, onChapterDrawn = {}),
        text = ReaderTextActions(
            onShareText = {},
            marks = MarkActions(
                onWrite = model::write,
                onRetry = model::retry,
                outcomes = model.outcomes,
                loadNote = model::note
            )
        )
    )
}
