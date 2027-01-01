package io.github.gamug.evangeliza.ui.chats

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.ui.charlar.CharlarTags
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val TITLE = "Chats guardados"
private const val FAITH = "¿Qué es la fe?"
private const val GRACE = "¿Qué es la gracia?"
private const val OPEN_FAILED = "No se pudo abrir el chat"
private const val DELETE_FAILED = "No se pudo borrar"
private const val WAIT_MILLIS = 5_000L

// The first chat that the harness saves.
private const val FAITH_ID = 1L

/** S-16 in the shell: deleting one chat or all of them from the drawer (AC-FR035-01 to AC-FR035-03). */
class SavedChatsDrawerDeleteTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val harness = ChatsHarness(composeRule)

    @Before
    fun setUp() {
        harness.start()
    }

    // Two saved chats, the second one (GRACE) open, and the drawer open on them.
    private fun openWithTwoChats() {
        harness.ask(FAITH)
        harness.openDrawer()
        composeRule.onNodeWithText("Nuevo chat").performClick()
        harness.ask(GRACE)
        harness.openDrawer()
        harness.waitForRow(FAITH)
    }

    private fun waitUntilGone(tag: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun waitUntilTextGone(text: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun chooseBorrar(title: String) {
        composeRule.onNode(harness.options(title)).performClick()
        composeRule.onNodeWithText("Borrar").performClick()
        harness.waitForTag(DELETE_DIALOG_TAG)
    }

    private fun confirm() {
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()
    }

    @Test
    fun cancelarKeepsEveryChatAndTheFocusReturnsToTheButtonThatAsked() {
        openWithTwoChats()

        chooseBorrar(FAITH)
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertIsFocused()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).performClick()

        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onNode(harness.row(FAITH)).assertIsDisplayed()
        composeRule.onNode(harness.row(GRACE)).assertIsDisplayed()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(harness.options(FAITH) and isFocused())
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun backIsCancelarAndTheDrawerStaysOpen() {
        openWithTwoChats()
        chooseBorrar(FAITH)

        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)

        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onNode(harness.row(FAITH)).assertIsDisplayed()
    }

    @Test
    fun deletingOneChatKeepsTheOthersTheDrawerOpenAndTheFocusOnTheTitle() {
        openWithTwoChats()

        chooseBorrar(FAITH)
        confirm()

        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(harness.row(FAITH)).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onNode(harness.row(GRACE)).assertIsDisplayed()
        harness.waitForTag(DELETE_SPOKEN_TAG)
        composeRule.onNodeWithText(TITLE).assertIsFocused()
        // No notice is drawn: the change is seen.
        composeRule.onAllNodesWithText(DELETE_FAILED).assertCountEquals(0)
    }

    @Test
    fun closingTheDrawerAfterADeletionDoesNotGiveTheFocusToTheField() {
        openWithTwoChats()
        chooseBorrar(FAITH)
        confirm()
        harness.waitForTag(DELETE_SPOKEN_TAG)

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(TITLE).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag(CharlarTags.FIELD).assertIsNotFocused()
        composeRule.onAllNodesWithTag(DELETE_SPOKEN_TAG).assertCountEquals(0)
    }

    @Test
    fun deletingTheOpenChatShowsANewEmptyChatAndKeepsTheDrawerOpen() {
        openWithTwoChats()

        chooseBorrar(GRACE)
        confirm()

        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(harness.row(GRACE)).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onNode(harness.row(FAITH)).assertIsDisplayed()
        composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).assertCountEquals(0)
    }

    @Test
    fun borrarTodoAsksHowManyThenEmptiesTheListAndTurnsItselfOff() {
        openWithTwoChats()

        composeRule.onNodeWithTag(DELETE_ALL_TAG).performClick()
        harness.waitForTag(DELETE_DIALOG_TAG)
        composeRule.onNodeWithText("¿Borrar todos los chats?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Se borrarán 2 chats de este dispositivo. No se puede deshacer."
        ).assertIsDisplayed()
        confirm()

        harness.waitForText("Aún no tienes chats guardados")
        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.onNodeWithTag(DELETE_ALL_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(DELETE_SPOKEN_TAG).assertExists()
        composeRule.onNodeWithText(TITLE).assertIsFocused()
        composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).assertCountEquals(0)
    }

    @Test
    fun theDialogStaysOpenWithItsButtonsOffUntilTheDeletionEnds() {
        openWithTwoChats()
        val gate = CompletableDeferred<Unit>()
        harness.chats.deleteGate = gate

        chooseBorrar(FAITH)
        confirm()

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasTestTag(DELETE_CONFIRM_TAG) and isNotEnabled())
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(DELETE_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).assertIsNotEnabled()

        gate.complete(Unit)

        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.onAllNodes(harness.row(FAITH)).assertCountEquals(0)
    }

    @Test
    fun aFailureClosesTheDialogKeepsEveryRowAndReintentarRepeatsTheDeletion() {
        openWithTwoChats()
        harness.chats.failDelete = true

        chooseBorrar(FAITH)
        confirm()

        harness.waitForText(DELETE_FAILED)
        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onNode(harness.row(FAITH)).assertIsDisplayed()
        composeRule.onNode(harness.row(GRACE)).assertIsDisplayed()

        harness.chats.failDelete = false
        composeRule.onNodeWithText("Reintentar").performClick()

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(harness.row(FAITH)).fetchSemanticsNodes().isEmpty()
        }
        // The same deletion again, without asking: no dialog came back and the other chat stays.
        composeRule.onAllNodesWithTag(DELETE_DIALOG_TAG).assertCountEquals(0)
        composeRule.onNode(harness.row(GRACE)).assertIsDisplayed()
    }

    @Test
    fun aChatThatWasAlreadyGoneCountsAsDeletedWithNoNotice() {
        openWithTwoChats()
        chooseBorrar(FAITH)
        // Another screen deleted it: the write does not announce a change, and the list still shows the row.
        runBlocking { harness.chats.delete(FAITH_ID) }

        confirm()

        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(harness.row(FAITH)).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onAllNodesWithText(DELETE_FAILED).assertCountEquals(0)
        composeRule.onNode(harness.row(GRACE)).assertIsDisplayed()
    }

    @Test
    fun theNoticeOfAChatThatDidNotOpenGoesWithThatChat() {
        openWithTwoChats()
        harness.chats.failOpen = true
        composeRule.onNode(harness.row(FAITH)).performClick()
        harness.waitForText(OPEN_FAILED)
        harness.chats.failOpen = false

        chooseBorrar(FAITH)
        confirm()

        waitUntilTextGone(OPEN_FAILED)
        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(OPEN_FAILED).assertCountEquals(0)
    }

    @Test
    fun aFailedDeletionShowsBeforeTheNoticeOfTheChatWhichComesBackAfterIt() {
        openWithTwoChats()
        harness.chats.failOpen = true
        composeRule.onNode(harness.row(FAITH)).performClick()
        harness.waitForText(OPEN_FAILED)
        harness.chats.failOpen = false
        harness.chats.failDelete = true

        // GRACE is not the chat that did not open, so its notice stays behind the new one.
        chooseBorrar(GRACE)
        confirm()

        harness.waitForText(DELETE_FAILED)
        composeRule.onAllNodesWithText(OPEN_FAILED).assertCountEquals(0)

        harness.chats.failDelete = false
        composeRule.onNodeWithText("Reintentar").performClick()

        harness.waitForText(OPEN_FAILED)
        composeRule.onAllNodesWithText(DELETE_FAILED).assertCountEquals(0)
    }
}
