package io.github.gamug.evangeliza.ui.chats

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val NAME = "El perdón de los enemigos"

/** The row of the chat whose name is changed (AC-FR034-02, answers 94 to 99). */
class ChatRenameRowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val field = TextFieldState(NAME)
    private val session = mutableStateOf(RenameSession(7L, NAME, field))
    private var saved = 0
    private var cancelled = 0

    private fun show() {
        composeRule.setContent {
            EvangelizaTheme {
                ChatRenameRow(
                    session.value,
                    RowActions(
                        onDelete = {},
                        onRename = {},
                        onSave = { saved++ },
                        onCancel = { cancelled++ }
                    )
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun theFieldHasTheLabelTheNameTheFocusAndTheCursorAtTheEnd() {
        show()

        composeRule.onNodeWithText("Nombre del chat").assertIsDisplayed()
        composeRule.onNodeWithTag(RENAME_FIELD_TAG).assertIsFocused()
        assertEquals(NAME, field.text.toString())
        assertEquals(NAME.length, field.selection.start)
        assertEquals(NAME.length, field.selection.end)
    }

    @Test
    fun guardarNombreAndCancelarCallTheirActions() {
        show()

        composeRule.onNodeWithContentDescription("Guardar nombre").performClick()
        composeRule.onNodeWithContentDescription("Cancelar el cambio de nombre").performClick()

        assertEquals(1, saved)
        assertEquals(1, cancelled)
    }

    @Test
    fun listoOnTheKeyboardSaves() {
        show()

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performImeAction()

        assertEquals(1, saved)
    }

    @Test
    fun anEmptyFieldTurnsGuardarNombreOffAndTypingTurnsItOn() {
        show()

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).performTextReplacement("")
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(RENAME_CANCEL_TAG).assertIsEnabled()

        composeRule.runOnUiThread { field.setTextAndPlaceCursorAtEnd("Otro") }
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsEnabled()
    }

    @Test
    fun whileSavingTheFieldAndBothButtonsAreOff() {
        show()

        composeRule.runOnUiThread { session.value = RenameSession(7L, NAME, field, saving = true) }

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(RENAME_CANCEL_TAG).assertIsNotEnabled()
    }
}
