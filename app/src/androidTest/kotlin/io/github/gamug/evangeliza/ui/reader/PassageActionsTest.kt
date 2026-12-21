package io.github.gamug.evangeliza.ui.reader

import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.core.content.IntentCompat
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

private const val SNACKBAR_FROM_SDK = 33

class PassageActionsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val chapter = Chapter(
        version = versionInfo("rvg_2004"),
        book = bookInfo(1, chapterCount = 2, name = "Libro inventado"),
        number = 2,
        verses = listOf(
            Verse(VerseId(1, 2, 1), "Primera frase falsa."),
            Verse(VerseId(1, 2, 2), "Segunda frase falsa."),
            Verse(VerseId(1, 2, 3), "Tercera frase falsa.")
        )
    )
    private val state = ChapterTextState()
    private val shared = mutableListOf<String>()

    private fun show() {
        composeRule.setContent {
            EvangelizaTheme {
                val snackbar = remember { SnackbarHostState() }
                val handlers = rememberSelectionHandlers(chapter, snackbar) { shared += it }
                Box {
                    ChapterText(chapter.verses, dropCap = false, state = state)
                    SelectionOverlay(
                        state = state,
                        actions = toolbarActions(state, false, handlers),
                        viewport = null,
                        modifier = Modifier
                    )
                    CopiedNotice(snackbar, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun select(from: Int, to: Int) {
        val paragraph = buildChapterParagraph(chapter.verses, false, SpanStyle()) { "V$it" }
        val spans = paragraph.verseSpans
        composeRule.runOnUiThread {
            state.selection = TextRange(spans[from - 1].textStart, spans[to - 1].end)
        }
        composeRule.waitForIdle()
    }

    private fun clipboardText(): String? {
        val manager = composeRule.activity.getSystemService(ClipboardManager::class.java)
        return manager.primaryClip?.getItemAt(0)?.text?.toString()
    }

    @Test
    fun copiarPutsTheTwoLinesOnTheClipboardAndClearsTheSelection() {
        show()
        select(from = 1, to = 3)

        composeRule.onNodeWithText("Copiar").performClick()
        composeRule.waitForIdle()

        assertEquals(
            "Primera frase falsa. Segunda frase falsa. Tercera frase falsa.\n" +
                "Libro inventado 2:1-3 (RVG 2004)",
            clipboardText()
        )
        assertNull(state.selection)
        composeRule.onNodeWithText("Copiar").assertDoesNotExist()
    }

    @Test
    fun copiarOfOneVerseUsesTheSingularNotice() {
        assumeTrue(Build.VERSION.SDK_INT < SNACKBAR_FROM_SDK)
        show()
        select(from = 2, to = 2)

        composeRule.onNodeWithText("Copiar").performClick()
        composeRule.waitForIdle()

        assertEquals("Segunda frase falsa.\nLibro inventado 2:2 (RVG 2004)", clipboardText())
        composeRule.onNodeWithText("Versículo copiado").assertIsDisplayed()
    }

    @Test
    fun copiarOfSeveralVersesShowsThePluralNoticeBeforeAndroid13() {
        assumeTrue(Build.VERSION.SDK_INT < SNACKBAR_FROM_SDK)
        show()
        select(from = 1, to = 2)

        composeRule.onNodeWithText("Copiar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Versículos copiados").assertIsDisplayed()
    }

    @Test
    fun copiarShowsNoNoticeFromAndroid13() {
        assumeTrue(Build.VERSION.SDK_INT >= SNACKBAR_FROM_SDK)
        show()
        select(from = 1, to = 2)

        composeRule.onNodeWithText("Copiar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Versículos copiados").assertDoesNotExist()
        composeRule.onNodeWithText("Versículo copiado").assertDoesNotExist()
    }

    @Test
    fun compartirPassesTheSameTextAndClearsTheSelection() {
        show()
        select(from = 2, to = 3)

        composeRule.onNodeWithText("Compartir").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf("Segunda frase falsa. Tercera frase falsa.\nLibro inventado 2:2-3 (RVG 2004)"),
            shared
        )
        assertNull(state.selection)
    }

    @Test
    fun sharePassageOpensAChooserForPlainText() {
        val started = mutableListOf<Intent>()
        val context = object : ContextWrapper(composeRule.activity) {
            override fun startActivity(intent: Intent) {
                started += intent
            }
        }

        val opened = context.sharePassage("Texto inventado\nReferencia", NoLogger)

        assertTrue(opened)
        val chooser = started.single()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = checkNotNull(
            IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)
        )
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals("Texto inventado\nReferencia", send.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun sharePassageReportsFalseWhenNoAppCanShare() {
        val context: Context = object : ContextWrapper(composeRule.activity) {
            override fun startActivity(intent: Intent) = throw ActivityNotFoundException()
        }

        assertFalse(context.sharePassage("Texto inventado", NoLogger))
    }

    private object NoLogger : AppLogger {
        override fun log(
            level: LogLevel,
            tag: String,
            message: String,
            fields: Map<String, Any?>,
            error: Throwable?
        ) = Unit
    }
}
