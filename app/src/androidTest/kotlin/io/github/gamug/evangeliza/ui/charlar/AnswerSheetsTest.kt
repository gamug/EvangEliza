package io.github.gamug.evangeliza.ui.charlar

import android.content.ClipboardManager
import android.content.Context
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.charlar.AnswerBlock
import io.github.gamug.evangeliza.domain.charlar.AnswerPart
import io.github.gamug.evangeliza.domain.charlar.AnswerSection
import io.github.gamug.evangeliza.domain.charlar.CheckedAnswer
import io.github.gamug.evangeliza.domain.charlar.Citation
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val VERSION = "Reina Valera 1909"
private const val QUESTION = "¿Qué enseña la Biblia sobre la fe y las obras?"
private const val SETTLE_MILLIS = 600L
private const val WAIT_MILLIS = 5_000L
private const val SHEET_SHARE = 0.9f
private val BOOKS = mapOf(49 to "Efesios")
private val EFE8 = Citation(listOf(Verse(VerseId(49, 2, 8), "Porque por gracia sois salvos")))
private val EFE9_10 = Citation(
    listOf(
        Verse(VerseId(49, 2, 9), "No por obras"),
        Verse(VerseId(49, 2, 10), "Hechura suya somos")
    )
)

private fun paragraph(text: String, vararg citations: Citation) =
    AnswerBlock.Paragraph(text, citations.toList())

private fun checked(vararg blocks: AnswerBlock, dropped: Int = 0, truncated: Boolean = false) =
    CheckedAnswer(
        "rv_1909",
        listOf(AnswerSection(AnswerPart.EXPLANATION, blocks.toList())),
        dropped,
        truncated
    )

private val SHORT = checked(paragraph("La fe salva.", EFE8), AnswerBlock.Quote(EFE9_10))

/** The sheets over the chat, shown by the stateless screen (S-23, S-24). */
class AnswerSheetsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<ChatMessage.Block>()
    private val verses = mutableListOf<Pair<VerseId, ChatMessage.Block>>()
    private val shared = mutableListOf<String>()
    private var closed = 0

    private fun block(answer: CheckedAnswer) =
        ChatMessage.Block(2, 1, "rv_1909", VERSION, BlockBody.Answer(answer, BOOKS))

    private fun actions() = SheetActions(
        onOpenAnswer = { opened += it },
        onOpenVerse = { id, block -> verses += id to block },
        onShare = { shared += it },
        onClose = { closed++ }
    )

    private fun show(
        answer: CheckedAnswer = SHORT,
        sheet: ChatSheet? = null,
        question: String = QUESTION,
        fontScale: Float = 1f
    ) {
        val state = CharlarUiState(
            mode = EffortMode.BUSCAR_EN_DETALLE,
            versionName = "Reina Valera 1858",
            messages = listOf(
                ChatMessage.Query(1, question, EffortMode.BUSCAR_EN_DETALLE),
                block(answer)
            ),
            sheet = sheet
        )
        val charlar = CharlarActions(
            onDraftChange = {},
            onSubmit = {},
            onSelectMode = {},
            onOpenPassage = { _, _ -> },
            banner = BannerActions(onUseBuscar = {}, onRetry = {}, sheet = actions())
        )
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                EvangelizaTheme { CharlarScreen(state, charlar) }
            }
        }
    }

    private fun inSheet(sheetTag: String, tag: String) =
        composeRule.onNode(hasTestTag(tag) and hasAnyAncestor(hasTestTag(sheetTag)))

    private fun clipboardText(): Pair<String?, String> {
        var text: Pair<String?, String> = null to ""
        composeRule.runOnUiThread {
            val manager = composeRule.activity.getSystemService(Context.CLIPBOARD_SERVICE)
                as ClipboardManager
            val clip = manager.primaryClip
            text = clip?.description?.label?.toString() to
                clip?.getItemAt(0)?.text?.toString().orEmpty()
        }
        return text
    }

    private fun pressBack() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        composeRule.waitForIdle()
    }

    // the actions button

    @Test
    fun everyAnswerEndsWithItsActionsButton() {
        show(checked(paragraph("Texto."), truncated = true))

        val button = composeRule.onNodeWithTag(CharlarTags.ANSWER_ACTIONS)
        button.assertHeightIsAtLeast(48.dp)
        button.assertContentDescriptionEquals("Acciones de la respuesta")
        val truncated = composeRule.onNodeWithTag(CharlarTags.TRUNCATED)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(button.fetchSemanticsNode().boundsInRoot.top >= truncated.bottom)

        button.performClick()

        assertEquals(listOf(2), opened.map { it.id })
    }

    // the preview

    @Test
    fun thePreviewShowsReferenceVersionVerificadaAndText() {
        show(sheet = ChatSheet.Preview(2, EFE9_10))

        inSheet(CharlarTags.PREVIEW, CharlarTags.PREVIEW_TEXT)
            .assertContentDescriptionEquals(
                "Versículo 9. No por obras Versículo 10. Hechura suya somos"
            )
        composeRule.onNode(
            hasAnyAncestor(hasTestTag(CharlarTags.PREVIEW)) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        ).assert(hasTextValue("Efesios 2:9-10"))
        composeRule.onNode(hasTextIn(CharlarTags.PREVIEW, VERSION)).assertIsDisplayed()
        composeRule.onNode(hasTextIn(CharlarTags.PREVIEW, "Verificada")).assertIsDisplayed()
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Efesios 2:9-10")
        ).assertExists()
    }

    @Test
    fun aSingleVersePreviewShowsItsReference() {
        show(sheet = ChatSheet.Preview(2, EFE8))

        composeRule.onNode(
            hasAnyAncestor(hasTestTag(CharlarTags.PREVIEW)) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        ).assert(hasTextValue("Efesios 2:8"))
        inSheet(CharlarTags.PREVIEW, CharlarTags.PREVIEW_TEXT)
            .assertContentDescriptionEquals("Versículo 8. Porque por gracia sois salvos")
    }

    @Test
    fun abrirCapituloReportsTheFirstVerse() {
        show(sheet = ChatSheet.Preview(2, EFE9_10))

        inSheet(CharlarTags.PREVIEW, CharlarTags.PREVIEW_OPEN).assertHeightIsAtLeast(48.dp)
        inSheet(CharlarTags.PREVIEW, CharlarTags.PREVIEW_OPEN).performClick()

        assertEquals(listOf(VerseId(49, 2, 9)), verses.map { it.first })
        assertEquals(2, verses.single().second.id)
    }

    @Test
    fun thePreviewClosesWithItsButtonAndWithBack() {
        show(sheet = ChatSheet.Preview(2, EFE8))
        val button = inSheet(CharlarTags.PREVIEW, CharlarTags.PREVIEW_CLOSE)
        button.assertContentDescriptionEquals("Cerrar vista previa")
        button.assertHeightIsAtLeast(48.dp)

        button.performClick()
        assertEquals(1, closed)

        pressBack()
        assertTrue(closed >= 2)
    }

    // the sheet of the answer

    @Test
    fun theSheetShowsTheWholeQuestionAndTheAnswer() {
        val long = QUESTION + " " + "Explica con detalle. ".repeat(12)
        show(sheet = ChatSheet.Answer(2), question = long)

        val question = inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_QUESTION)
        question.assert(hasTextValue("Pregunta: $long"))
        val layout = question.fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action
        val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        layout?.invoke(results)
        assertTrue(results.isNotEmpty() && !results.first().hasVisualOverflow)
        composeRule.onNode(hasTextIn(CharlarTags.ANSWER_SHEET, "Respuesta")).assertIsDisplayed()
        composeRule.onNode(hasTextIn(CharlarTags.ANSWER_SHEET, "Análisis bíblico · $VERSION"))
            .assertIsDisplayed()
        composeRule.onNode(hasTextIn(CharlarTags.ANSWER_SHEET, "La fe salva."))
            .assertIsDisplayed()
    }

    @Test
    fun chipsInTheSheetAreNotButtons() {
        show(sheet = ChatSheet.Answer(2))

        val chip = inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.citation(VerseId(49, 2, 8)))

        chip.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        chip.assertContentDescriptionEquals("Efesios 2:8, Verificada")
    }

    @Test
    fun theSheetShowsTheTruncatedLineAndLeavesOutTheDroppedNote() {
        show(checked(paragraph("Texto."), dropped = 2, truncated = true), ChatSheet.Answer(2))

        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.TRUNCATED).assertExists()
        composeRule.onNode(
            hasTestTag(CharlarTags.DROPPED) and hasAnyAncestor(hasTestTag(CharlarTags.ANSWER_SHEET))
        ).assertDoesNotExist()
        composeRule.onNode(
            hasTestTag(CharlarTags.ANSWER_ACTIONS) and
                hasAnyAncestor(hasTestTag(CharlarTags.ANSWER_SHEET))
        ).assertDoesNotExist()
    }

    @Test
    fun copiarPutsTheTextOnTheClipboardAndKeepsTheSheet() {
        show(sheet = ChatSheet.Answer(2))

        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_COPY).performClick()
        composeRule.waitForIdle()

        val (label, text) = clipboardText()
        assertEquals("Respuesta", label)
        assertEquals(
            "$QUESTION\n\nLa fe salva. (Efesios 2:8, RV 1909)\n\n" +
                "No por obras Hechura suya somos\nEfesios 2:9-10 (RV 1909)\n\n" +
                "Análisis bíblico · Evangeliza",
            text
        )
        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_COPY).assertIsDisplayed()
        assertEquals(0, closed)
    }

    private fun copyInTheSheet(sdk: Int) {
        val block = block(SHORT)
        composeRule.setContent {
            EvangelizaTheme { AnswerSheet(block, QUESTION, actions(), sdk) }
        }
        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_COPY).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun respuestaCopiadaShowsOnlyBeforeAndroid13() {
        copyInTheSheet(sdk = 32)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText("Respuesta copiada").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun respuestaCopiadaStaysHiddenFromAndroid13() {
        copyInTheSheet(sdk = 33)
        Thread.sleep(SETTLE_MILLIS)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Respuesta copiada").assertDoesNotExist()
    }

    @Test
    fun compartirSendsTheSameTextAndCloses() {
        show(sheet = ChatSheet.Answer(2))

        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_SHARE).performClick()
        composeRule.waitForIdle()

        assertEquals(1, shared.size)
        assertTrue(shared.single().startsWith("$QUESTION\n\nLa fe salva."))
        assertTrue(shared.single().endsWith("\n\nAnálisis bíblico · Evangeliza"))
        assertEquals(1, closed)
    }

    @Test
    fun aLongQuestionAndAnswerKeepTheButtonsVisible() {
        val paragraphs = (1..40).map { paragraph("Párrafo $it de la respuesta. ".repeat(6)) }
        show(
            checked(*paragraphs.toTypedArray(), truncated = true),
            ChatSheet.Answer(2),
            question = "¿Una pregunta muy larga? ".repeat(30)
        )

        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_COPY).assertIsDisplayed()
        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_SHARE).assertIsDisplayed()
        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_CLOSE).assertIsDisplayed()
        // The tagged node is the whole dialog window, so the sheet's top is read from its close
        // button: the sheet stops at 90 % of the window, so the button is in the lower 90 %.
        val window = composeRule.onNodeWithTag(CharlarTags.ANSWER_SHEET).fetchSemanticsNode()
            .boundsInWindow
        val close = inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_CLOSE)
            .fetchSemanticsNode().boundsInWindow
        val copy = inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_COPY)
            .fetchSemanticsNode().boundsInWindow
        val density = composeRule.activity.resources.displayMetrics.density
        assertTrue(
            "window=$window close=$close copy=$copy density=$density",
            close.top >= window.height * (1 - SHEET_SHARE)
        )
    }

    @Test
    fun bothSheetsFitAtTwoHundredPercent() {
        show(sheet = ChatSheet.Preview(2, EFE9_10), fontScale = 2f)
        inSheet(CharlarTags.PREVIEW, CharlarTags.PREVIEW_OPEN).assertIsDisplayed()
        inSheet(CharlarTags.PREVIEW, CharlarTags.PREVIEW_CLOSE).assertIsDisplayed()
    }

    @Test
    fun theAnswerSheetFitsAtTwoHundredPercent() {
        show(sheet = ChatSheet.Answer(2), fontScale = 2f)

        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_COPY).assertIsDisplayed()
        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_SHARE).assertIsDisplayed()
        inSheet(CharlarTags.ANSWER_SHEET, CharlarTags.ANSWER_SHEET_CLOSE).assertIsDisplayed()
    }
}

private fun hasTextValue(text: String) = SemanticsMatcher("has text $text") { node ->
    node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text } == text
}

private fun hasTextIn(sheetTag: String, text: String) =
    hasAnyAncestor(hasTestTag(sheetTag)) and hasTextValue(text)
