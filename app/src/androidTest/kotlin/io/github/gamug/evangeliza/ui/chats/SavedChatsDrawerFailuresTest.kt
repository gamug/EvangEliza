package io.github.gamug.evangeliza.ui.chats

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.charlar.CharlarTags
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val TITLE = "Chats guardados"
private const val FAITH = "¿Qué es la fe?"
private const val GRACE = "¿Qué es la gracia?"
private const val OPEN_FAILED = "No se pudo abrir el chat"
private const val SAVE_FAILED = "No se pudo guardar"
private const val WAIT_MILLIS = 5_000L
private const val SNACKBAR_START_MILLIS = 1_500L

/** The failures of the drawer of the saved chats and where their notices show (AC-FR034-01, FR-012). */
class SavedChatsDrawerFailuresTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val harness = ChatsHarness(composeRule)

    @Before
    fun setUp() {
        harness.start()
    }

    // Two saved chats, the second one open, and the drawer open on them.
    private fun openWithTwoChats() {
        harness.ask(FAITH)
        harness.openDrawer()
        composeRule.onNodeWithText("Nuevo chat").performClick()
        harness.ask(GRACE)
        harness.openDrawer()
        harness.waitForRow(FAITH)
    }

    private fun waitForCount(text: String, count: Int) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().size == count
        }
    }

    @Test
    fun aChatThatCannotBeOpenedKeepsTheDrawerAndTheChatAndReintentarOpensItLater() {
        openWithTwoChats()
        harness.chats.failOpen = true

        composeRule.onNode(harness.row(FAITH)).performClick()
        harness.waitForText(OPEN_FAILED)

        composeRule.onNodeWithText(TITLE).assertIsDisplayed()
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertTextContains(GRACE)
        composeRule.onAllNodesWithText(OPEN_FAILED).assertCountEquals(1)

        harness.chats.failOpen = false
        composeRule.onNodeWithText("Reintentar").performClick()
        waitForCount(TITLE, 0)

        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertTextContains(FAITH)
    }

    @Test
    fun closingTheDrawerRemovesTheNoticeOfAChatThatDidNotOpen() {
        openWithTwoChats()
        harness.chats.failOpen = true
        composeRule.onNode(harness.row(FAITH)).performClick()
        harness.waitForText(OPEN_FAILED)

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        waitForCount(OPEN_FAILED, 0)
        // The snackbar over the field would start a moment after the close: wait it out and see it stay gone.
        composeRule.waitForIdle()
        Thread.sleep(SNACKBAR_START_MILLIS)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(OPEN_FAILED).assertCountEquals(0)
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertTextContains(GRACE)
    }

    @Test
    fun aFailedSaveShowsInTheDrawerThenOverTheFieldAfterItClosesNeverInBoth() {
        harness.chats.failAdd = true
        harness.ask(FAITH)
        harness.waitForText(SAVE_FAILED)
        val inDrawer = hasText(SAVE_FAILED) and hasAnyAncestor(hasTestTag(SAVED_CHATS_PANEL_TAG))

        harness.openDrawer()
        harness.waitFor(inDrawer)
        waitForCount(SAVE_FAILED, 1)

        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        waitForCount(TITLE, 0)
        waitForCount(SAVE_FAILED, 1)
        composeRule.onAllNodes(inDrawer).assertCountEquals(0)
    }

    @Test
    fun closingTheDrawerWhileAChatOpensDoesNotCancelTheOpening() {
        openWithTwoChats()
        val gate = CompletableDeferred<Unit>()
        harness.chats.openGate = gate

        composeRule.onNode(harness.row(FAITH)).performClick()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        waitForCount(TITLE, 0)
        gate.complete(Unit)

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).fetchSemanticsNodes().let {
                it.size == 1 && it.single().config.getOrNull(SemanticsProperties.Text)
                    ?.any { text -> text.text == FAITH } == true
            }
        }
    }

    @Test
    fun aFailureAfterTheDrawerClosedShowsOverTheFieldWithReintentarNotInTheDrawer() {
        openWithTwoChats()
        val gate = CompletableDeferred<Unit>()
        harness.chats.openGate = gate
        harness.chats.failOpen = true

        composeRule.onNode(harness.row(FAITH)).performClick()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        waitForCount(TITLE, 0)
        gate.complete(Unit)
        harness.waitForText(OPEN_FAILED)

        composeRule.onAllNodesWithText(OPEN_FAILED).assertCountEquals(1)
        val inDrawer = hasText(OPEN_FAILED) and hasAnyAncestor(hasTestTag(SAVED_CHATS_PANEL_TAG))
        composeRule.onAllNodes(inDrawer).assertCountEquals(0)
        val notice = composeRule.onNodeWithText(OPEN_FAILED).getUnclippedBoundsInRoot()
        val field = composeRule.onNodeWithTag(CharlarTags.FIELD).getUnclippedBoundsInRoot()
        assertTrue("the notice is above the field", notice.bottom <= field.top)
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertTextContains(GRACE)
        harness.chats.failOpen = false
        composeRule.onNodeWithText("Reintentar").performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(OPEN_FAILED).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertTextContains(FAITH)
    }

    @Test
    fun aFailedLoadShowsTheMessageAndReintentarReadsTheListAgain() {
        harness.chats.failList = true
        harness.openDrawer()
        harness.waitForText("No se pudieron cargar tus chats")

        harness.chats.failList = false
        composeRule.onNodeWithText("Reintentar").performClick()

        harness.waitForText("Aún no tienes chats guardados")
    }

    @Test
    fun aFailedSwitchChangeKeepsTheValueAndReintentarStoresIt() {
        harness.settings.failWrites = true
        harness.openDrawer()
        composeRule.onNode(isToggleable()).performClick()
        harness.waitForText(SAVE_FAILED)

        composeRule.onNode(isToggleable()).assertIsOn()

        harness.settings.failWrites = false
        composeRule.onNodeWithText("Reintentar").performClick()
        waitForCount(SAVE_FAILED, 0)

        composeRule.onNode(isToggleable()).assertIsOff()
    }
}
