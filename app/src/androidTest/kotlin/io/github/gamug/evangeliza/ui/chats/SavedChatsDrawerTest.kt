package io.github.gamug.evangeliza.ui.chats

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import io.github.gamug.evangeliza.ui.charlar.CharlarTags
import io.github.gamug.evangeliza.ui.drawer.DRAWER_TAB_HISTORY_TAG
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val TITLE = "Chats guardados"
private const val FAITH = "¿Qué es la fe?"
private const val GRACE = "¿Qué es la gracia?"
private const val FOLLOW_UP = "�Y la esperanza?"
private const val HISTORY_MENU = "Abrir historial y marcadores"

/** S-16 in the shell: the drawer of the saved chats opens from Charlar and takes the chat in and out (AC-FR034-01). */
class SavedChatsDrawerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val chats = ChatsHarness(composeRule)

    @Before
    fun setUp() {
        chats.start()
    }

    private fun assertClosed() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText(TITLE).assertDoesNotExist()
    }

    @Test
    fun theMenuOpensTheDrawerAndCerrarClosesIt() {
        chats.openDrawer()
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onNodeWithText("Nuevo chat").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertClosed()
    }

    @Test
    fun theScrimClosesTheDrawer() {
        chats.openDrawer()

        composeRule.onRoot().performTouchInput { click(Offset(width - 4f, height / 2f)) }

        assertClosed()
    }

    @Test
    fun backClosesTheDrawerAndStaysInCharlar() {
        chats.openDrawer()

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        assertClosed()
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(CharlarTags.FIELD).assertIsDisplayed()
    }

    @Test
    fun anOpenedChatClosesTheDrawerAndShowsItsLastMessage() {
        chats.ask(FAITH)
        chats.ask(FOLLOW_UP)
        chats.openDrawer()
        composeRule.onNodeWithText("Nuevo chat").performClick()
        chats.ask(GRACE)
        chats.openDrawer()
        chats.waitForRow(FAITH)

        composeRule.onNode(chats.row(FAITH)).performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).fetchSemanticsNodes().any {
                it.config.getOrNull(SemanticsProperties.Text)?.any { text ->
                    text.text == FOLLOW_UP
                } ==
                    true
            }
        }
        assertClosed()
        // The log scrolls to the end: the last question is on screen, and the other chat's last one is not.
        composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).onLast().assertTextContains(FOLLOW_UP)
    }

    @Test
    fun tappingTheOpenChatOnlyClosesTheDrawer() {
        chats.ask(FAITH)
        chats.openDrawer()
        chats.waitForRow(FAITH)

        composeRule.onNode(chats.row(FAITH)).performClick()

        assertClosed()
        composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).assertCountEquals(1)
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertTextContains(FAITH)
    }

    @Test
    fun aSavedChatShowsMarkedAsOpenAndIsReadAsOpen() {
        chats.ask(FAITH)
        chats.openDrawer()
        chats.waitForRow(FAITH)

        composeRule.onNode(chats.row(FAITH)).assertIsSelected()
        composeRule.onNode(chats.row("Chat abierto. $FAITH")).assertExists()
    }

    @Test
    fun openingTheDrawerHidesTheKeyboardAndTakesTheFocusOutOfTheField() {
        composeRule.onNodeWithTag(CharlarTags.FIELD).performClick()
        composeRule.onNodeWithTag(CharlarTags.FIELD).assertIsFocused()

        chats.openDrawerWithKeyboardUp()

        composeRule.onNodeWithTag(CharlarTags.FIELD).assertIsNotFocused()
        composeRule.waitUntil(5_000) { !chats.keyboardShows() }
    }

    @Test
    fun nuevoChatEmptiesTheChatAndTheFieldAndOpensNoKeyboard() {
        chats.ask(FAITH)
        composeRule.onNodeWithTag(CharlarTags.FIELD).performTextInput("un borrador")
        chats.hideKeyboard()
        chats.openDrawer()

        composeRule.onNodeWithText("Nuevo chat").performClick()

        assertClosed()
        composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).assertCountEquals(0)
        composeRule.onNodeWithTag(CharlarTags.EMPTY).assertIsDisplayed()
        composeRule.onNodeWithTag(CharlarTags.FIELD).assert(
            SemanticsMatcher("the field is empty") {
                it.config.getOrNull(SemanticsProperties.EditableText)?.text == ""
            }
        )
        composeRule.onNodeWithTag(CharlarTags.FIELD).assertIsNotFocused()
    }

    @Test
    fun aSwipeInCharlarWithTheDrawerClosedDoesNotOpenIt() {
        composeRule.onRoot().performTouchInput { swipeRight() }

        assertClosed()
    }

    @Test
    fun anotherTabClosesTheDrawerAndTheLeerDrawerStillShowsLeer() {
        chats.openDrawer()

        // The scrim covers the bar, so the tab is chosen through its action.
        composeRule.onNodeWithTag(
            TopLevelTab.Leer.tabTag
        ).performSemanticsAction(SemanticsActions.OnClick)
        assertClosed()
        composeRule.onNodeWithContentDescription(HISTORY_MENU).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(DRAWER_TAB_HISTORY_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(TITLE).assertDoesNotExist()
    }
}
