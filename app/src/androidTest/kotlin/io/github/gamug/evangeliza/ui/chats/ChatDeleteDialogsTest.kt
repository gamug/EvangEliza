package io.github.gamug.evangeliza.ui.chats

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val LONG = 100
private const val CUT = 80
private const val THREE = 3

/** The two confirmation dialogs of the drawer (AC-FR035-01 and AC-FR035-02, answers 86 to 88). */
class ChatDeleteDialogsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val shown = mutableStateOf<DeleteTarget?>(null)
    private val count = mutableStateOf(THREE)
    private val deleting = mutableStateOf(false)
    private var confirmed = 0
    private var cancelled = 0

    private fun show(target: DeleteTarget) {
        shown.value = target
        composeRule.setContent {
            EvangelizaTheme {
                shown.value?.let {
                    ChatDeleteDialog(
                        asking = it,
                        count = count.value,
                        deleting = deleting.value,
                        onConfirm = { confirmed++ },
                        onCancel = { cancelled++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun pressBack() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        composeRule.waitForIdle()
    }

    @Test
    fun theDialogOfOneChatNamesItAndCancelarHasTheFocus() {
        show(DeleteTarget.One(7L, "El perdón de los enemigos"))

        composeRule.onNodeWithText("¿Borrar este chat?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "«El perdón de los enemigos» se borrará de este dispositivo. No se puede deshacer."
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertIsFocused()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertTextEquals("Cancelar")
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).assertTextEquals("Borrar")
    }

    @Test
    fun aVeryLongNameIsCutAtEightyCharactersWithAnEllipsis() {
        val name = "x".repeat(LONG)
        show(DeleteTarget.One(7L, name))

        val cut = "x".repeat(CUT) + "…"
        composeRule.onNodeWithText(
            "«$cut» se borrará de este dispositivo. No se puede deshacer."
        ).assertIsDisplayed()
    }

    @Test
    fun theDialogOfAllChatsSaysHowManyAndHasASingularForm() {
        show(DeleteTarget.All)

        composeRule.onNodeWithText("¿Borrar todos los chats?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Se borrarán 3 chats de este dispositivo. No se puede deshacer."
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).assertTextEquals("Borrar todo")
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertIsFocused()

        composeRule.runOnUiThread { count.value = 1 }
        composeRule.onNodeWithText(
            "Se borrará 1 chat de este dispositivo. No se puede deshacer."
        ).assertIsDisplayed()
    }

    @Test
    fun cancelarAndBackAreBothCancelar() {
        show(DeleteTarget.All)

        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).performClick()
        assertEquals(1, cancelled)

        pressBack()
        assertEquals(2, cancelled)
        assertEquals(0, confirmed)
    }

    @Test
    fun borrarConfirmsAndNothingElseDoes() {
        show(DeleteTarget.One(7L, "uno"))

        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).assertIsEnabled().performClick()

        assertEquals(1, confirmed)
        assertEquals(0, cancelled)
    }

    @Test
    fun whileTheDeletionRunsTheDialogStaysAndBothButtonsAreOff() {
        show(DeleteTarget.One(7L, "uno"))

        composeRule.runOnUiThread { deleting.value = true }

        composeRule.onNodeWithTag(DELETE_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).assertIsNotEnabled()

        composeRule.runOnUiThread { shown.value = null }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag(DELETE_DIALOG_TAG).assertCountEquals(0)
    }

    @Test
    fun theTitleOfTheDialogIsAHeading() {
        show(DeleteTarget.One(7L, "uno"))

        composeRule.onNodeWithText("¿Borrar este chat?").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        )
    }
}
