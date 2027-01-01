package io.github.gamug.evangeliza.ui.chats

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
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
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val TITLE = "Chats guardados"
private const val FAITH = "¿Qué es la fe?"
private const val GRACE = "¿Qué es la gracia?"
private const val NEW_NAME = "La fe y las obras"
private const val SAVE_FAILED = "No se pudo guardar"
private const val WAIT_MILLIS = 5_000L

// The first chat that the harness saves.
private const val FAITH_ID = 1L

/** S-16 in the shell: changing the name of a chat from the drawer (AC-FR034-02). */
class SavedChatsDrawerRenameTest {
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

    private fun startRenaming(title: String) {
        composeRule.onNode(harness.options(title)).performClick()
        composeRule.onNodeWithText("Cambiar nombre").performClick()
        harness.waitForTag(RENAME_FIELD_TAG)
    }

    private fun typeAndSave(name: String) {
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement(name)
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).performClick()
    }

    private fun waitUntilGone(tag: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun back() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun theRowBecomesTheFieldWithTheNameFocusedAndTheKeyboardUp() {
        openWithTwoChats()

        startRenaming(FAITH)

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).assertIsDisplayed()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasTestTag(RENAME_FIELD_TAG) and isFocused())
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(WAIT_MILLIS) { harness.keyboardShows() }
        composeRule.onAllNodes(harness.options(FAITH)).assertCountEquals(0)
        composeRule.onNode(harness.options(GRACE)).assertIsDisplayed()
    }

    @Test
    fun savingChangesTheNameKeepsTheOrderAndReturnsTheFocusToThatChatsButton() {
        openWithTwoChats()
        val before = composeRule.onNode(harness.row(GRACE)).getBoundsInRoot().top

        startRenaming(FAITH)
        typeAndSave(NEW_NAME)

        waitUntilGone(RENAME_FIELD_TAG)
        harness.waitForRow(NEW_NAME)
        composeRule.onAllNodes(harness.row(FAITH)).assertCountEquals(0)
        // The chat does not move: the open chat is still the newest, so it stays first.
        assertEquals(before, composeRule.onNode(harness.row(GRACE)).getBoundsInRoot().top)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(harness.options(NEW_NAME) and isFocused())
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onAllNodesWithText(SAVE_FAILED).assertCountEquals(0)
    }

    @Test
    fun listoOnTheKeyboardSavesTheName() {
        openWithTwoChats()
        startRenaming(FAITH)

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement(NEW_NAME)
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performImeAction()

        harness.waitForRow(NEW_NAME)
        waitUntilGone(RENAME_FIELD_TAG)
    }

    @Test
    fun theSameNameClosesTheFieldWithNoWrite() {
        openWithTwoChats()
        startRenaming(FAITH)

        composeRule.onNodeWithTag(RENAME_SAVE_TAG).performClick()

        waitUntilGone(RENAME_FIELD_TAG)
        assertEquals(0, harness.chats.renames)
        composeRule.onNode(harness.row(FAITH)).assertIsDisplayed()
    }

    @Test
    fun anEmptyNameTurnsGuardarNombreOffAndListoDoesNothing() {
        openWithTwoChats()
        startRenaming(FAITH)

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement("")
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performImeAction()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).assertIsDisplayed()
        assertEquals(0, harness.chats.renames)

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement("x")
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsEnabled()
    }

    @Test
    fun aFailureKeepsTheFieldAndTheTextAndReintentarSavesWhatTheFieldSays() {
        openWithTwoChats()
        harness.chats.failRename = true
        startRenaming(FAITH)

        typeAndSave(NEW_NAME)

        harness.waitForText(SAVE_FAILED)
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsEnabled()
        composeRule.onNode(harness.row(GRACE)).assertIsDisplayed()

        harness.chats.failRename = false
        composeRule.onNodeWithText("Reintentar").performClick()

        harness.waitForRow(NEW_NAME)
        waitUntilGone(RENAME_FIELD_TAG)
    }

    @Test
    fun whileSavingTheFieldStaysWithItsButtonsOffUntilTheWriteEnds() {
        openWithTwoChats()
        val gate = CompletableDeferred<Unit>()
        harness.chats.renameGate = gate
        startRenaming(FAITH)

        typeAndSave(NEW_NAME)

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(
                hasTestTag(RENAME_SAVE_TAG) and isNotEnabled()
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(RENAME_CANCEL_TAG).assertIsNotEnabled()

        gate.complete(Unit)

        waitUntilGone(RENAME_FIELD_TAG)
        harness.waitForRow(NEW_NAME)
    }

    @Test
    fun cancelarBringsBackTheOldNameAndTheFocusToTheButton() {
        openWithTwoChats()
        startRenaming(FAITH)
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement(NEW_NAME)

        composeRule.onNodeWithTag(RENAME_CANCEL_TAG).performClick()

        waitUntilGone(RENAME_FIELD_TAG)
        composeRule.onNode(harness.row(FAITH)).assertIsDisplayed()
        composeRule.onAllNodes(harness.row(NEW_NAME)).assertCountEquals(0)
        assertEquals(0, harness.chats.renames)
    }

    @Test
    fun backLeavesTheFieldFirstAndTheNextBackClosesTheDrawer() {
        openWithTwoChats()
        startRenaming(FAITH)
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement(NEW_NAME)

        back()

        waitUntilGone(RENAME_FIELD_TAG)
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onNode(harness.row(FAITH)).assertIsDisplayed()

        back()

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(TITLE).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun closingTheDrawerDiscardsTheTextSilently() {
        openWithTwoChats()
        startRenaming(FAITH)
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement(NEW_NAME)
        harness.hideKeyboard()

        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(TITLE).fetchSemanticsNodes().isEmpty()
        }
        harness.openDrawer()
        harness.waitForRow(FAITH)

        composeRule.onAllNodesWithTag(RENAME_FIELD_TAG).assertCountEquals(0)
        assertEquals(0, harness.chats.renames)
        composeRule.onAllNodesWithText(SAVE_FAILED).assertCountEquals(0)
    }

    @Test
    fun renamingAnotherChatLeavesOnlyOneField() {
        openWithTwoChats()
        startRenaming(FAITH)

        composeRule.onNode(harness.options(GRACE)).performClick()
        composeRule.onNodeWithText("Cambiar nombre").performClick()

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(harness.options(FAITH)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag(RENAME_FIELD_TAG).assertCountEquals(1)
    }

    @Test
    fun renamingTheOpenChatKeepsTheDrawerOpenAndTheChat() {
        openWithTwoChats()

        startRenaming(GRACE)
        typeAndSave(NEW_NAME)

        harness.waitForRow(NEW_NAME)
        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
    }

    @Test
    fun aChatThatWasAlreadyGoneClosesTheFieldReadsTheListAndShowsNoNotice() {
        openWithTwoChats()
        startRenaming(FAITH)
        runBlocking { harness.chats.delete(FAITH_ID) }

        typeAndSave(NEW_NAME)

        waitUntilGone(RENAME_FIELD_TAG)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(harness.row(FAITH)).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onAllNodesWithText(SAVE_FAILED).assertCountEquals(0)
        composeRule.onNode(harness.row(GRACE)).assertIsDisplayed()
    }

    @Test
    fun borrarTodoWithAFieldOpenLeavesNoFieldAndTheNextBackClosesTheDrawer() {
        openWithTwoChats()
        startRenaming(FAITH)
        harness.hideKeyboard()

        composeRule.onNodeWithTag(DELETE_ALL_TAG).performClick()
        harness.waitForTag(DELETE_DIALOG_TAG)
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()
        harness.waitForText("Aún no tienes chats guardados")
        waitUntilGone(DELETE_DIALOG_TAG)
        composeRule.onAllNodesWithTag(RENAME_FIELD_TAG).assertCountEquals(0)

        back()

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(TITLE).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun deletingTheChatThatIsRenamedEndsTheFieldAndTheNextBackClosesTheDrawer() {
        openWithTwoChats()
        startRenaming(FAITH)
        harness.hideKeyboard()
        runBlocking { harness.chats.delete(FAITH_ID) }

        composeRule.onNodeWithTag(DELETE_ALL_TAG).performClick()
        harness.waitForTag(DELETE_DIALOG_TAG)
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()
        waitUntilGone(RENAME_FIELD_TAG)

        back()

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(TITLE).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun openingAnotherChatDiscardsTheTypedText() {
        openWithTwoChats()
        startRenaming(GRACE)
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement(NEW_NAME)
        harness.hideKeyboard()

        composeRule.onNode(harness.row(FAITH)).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(TITLE).fetchSemanticsNodes().isEmpty()
        }
        harness.openDrawer()
        harness.waitForRow(GRACE)

        composeRule.onAllNodesWithTag(RENAME_FIELD_TAG).assertCountEquals(0)
        composeRule.onAllNodes(harness.row(NEW_NAME)).assertCountEquals(0)
        assertEquals(0, harness.chats.renames)
    }

    @Test
    fun theKeyboardDoesNotHideTheFieldOfTheLastChat() {
        openWithTwoChats()

        startRenaming(GRACE)
        composeRule.waitUntil(WAIT_MILLIS) { harness.keyboardShows() }
        composeRule.waitForIdle()

        val field = composeRule.onNodeWithTag(RENAME_FIELD_TAG)
        field.assertIsDisplayed()
        val root = ViewCompat.getRootWindowInsets(composeRule.activity.window.decorView)
        val keyboardTop = composeRule.activity.window.decorView.height -
            (root?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0)
        val bottom = field.fetchSemanticsNode().boundsInWindow.bottom
        assertTrue("field bottom $bottom under keyboard top $keyboardTop", bottom <= keyboardTop)
    }
}
