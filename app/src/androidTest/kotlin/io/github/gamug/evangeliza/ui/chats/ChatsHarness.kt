package io.github.gamug.evangeliza.ui.chats

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.EffortRouting
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.charlar.CharlarTags
import io.github.gamug.evangeliza.ui.charlar.rememberCharlarScreens
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.fakeVersion
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private const val WAIT_MILLIS = 5_000L
private const val JOHN = 43
private val CARD = BuscarItem(VerseId(JOHN, 11, 35), "Juan 11:35", "Jesús lloró", emptyList(), true)

/** The router of these tests: every question in Buscar finds one card, and nothing reaches a provider. */
private object OneCardRouter : EffortRouting {
    override suspend fun route(
        mode: EffortMode,
        query: String,
        version: VersionInfo,
        onPhase: (DetallePhase) -> Unit
    ): EffortAnswer =
        EffortAnswer.Buscar(BuscarResult.Words(version, listOf(CARD), false, limit = 15))
}

/**
 * The shell with the real Charlar screen over saved chats in memory ([chats]) and a switch that can fail to store
 * ([settings]); [start] shows it and goes to Charlar. Nothing reaches a provider or the disk.
 */
class ChatsHarness(private val rule: AndroidComposeTestRule<*, ComponentActivity>) {
    val chats = InMemoryChats()
    val settings = FlakySettings()
    private val bible = FakeReadingRepository(
        fakeVersion("rvg_2004", listOf(bookInfo(JOHN, chapterCount = 3, name = "Juan")))
    )
    private val container = FakeAppContainer(bible).also {
        it.routing = OneCardRouter
        it.chats = chats
        it.historyStore = settings
    }

    fun start() {
        rule.setContent {
            EvangelizaTheme {
                AppShell(
                    leerScreens = rememberReaderScreens(container, focusTitle = false),
                    otherScreens = OtherTabScreens(
                        charlar = rememberCharlarScreens(container),
                        ajustes = rememberAjustesScreens(container)
                    )
                )
            }
        }
        rule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        rule.waitForIdle()
    }

    /** Types [question] and sends it; returns when its answer is on the screen. */
    fun ask(question: String) {
        val answered = rule.onAllNodesWithTag(CharlarTags.RESULTS).fetchSemanticsNodes().size
        rule.onNodeWithTag(CharlarTags.FIELD).performTextReplacement(question)
        rule.onNodeWithTag(CharlarTags.SEND).performClick()
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithTag(CharlarTags.RESULTS).fetchSemanticsNodes().size > answered
        }
        hideKeyboard()
    }

    /**
     * Hides the keyboard without touching the focus of the field. This activity has no inset handling, so a keyboard
     * that stays pans the window and moves the top bar out of reach of a tap.
     */
    fun hideKeyboard() {
        rule.runOnUiThread {
            val window = rule.activity.window
            WindowCompat.getInsetsController(
                window,
                window.decorView
            ).hide(WindowInsetsCompat.Type.ime())
        }
        rule.waitForIdle()
    }

    fun openDrawer() {
        rule.onNodeWithContentDescription(MENU).performClick()
        rule.waitForIdle()
    }

    /** Opens the drawer with the keyboard up, through the action: a tap is out of reach when the window pans. */
    fun openDrawerWithKeyboardUp() {
        rule.onNodeWithContentDescription(MENU).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    fun keyboardShows(): Boolean {
        val root = ViewCompat.getRootWindowInsets(rule.activity.window.decorView)
        return root?.isVisible(WindowInsetsCompat.Type.ime()) == true
    }

    fun waitFor(matcher: SemanticsMatcher) {
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    fun waitForTag(tag: String) {
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    fun waitForText(text: String) {
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    fun waitForRow(title: String) {
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodes(row(title)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** The row of the chat titled [title] in the list of the drawer, not its button "Opciones de <título>". */
    fun row(title: String): SemanticsMatcher = hasContentDescription(title, substring = true) and
        !hasContentDescription(OPTIONS, substring = true) and
        hasAnyAncestor(hasTestTag(SAVED_CHATS_LIST_TAG))

    /** The button "Opciones de <título>" of the chat titled [title]. */
    fun options(title: String): SemanticsMatcher = hasContentDescription("$OPTIONS$title")

    companion object {
        const val MENU = "Abrir chats guardados"
        const val OPTIONS = "Opciones de "
    }
}
