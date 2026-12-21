package io.github.gamug.evangeliza.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** The New Testament question, alone. */
class NewTestamentDialogTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var confirms = 0
    private var dismisses = 0
    private var moves by mutableStateOf(false)

    private fun show(moves: Boolean) {
        this.moves = moves
        composeRule.setContent {
            EvangelizaTheme {
                NewTestamentDialog(
                    moves = this.moves,
                    onConfirm = { confirms++ },
                    onDismiss = { dismisses++ }
                )
            }
        }
    }

    @Test
    fun showsTheTitleTheBodyAndBothButtons() {
        show(moves = false)

        composeRule.onNodeWithText("Solo Nuevo Testamento").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Reina Valera 1858 contiene solo el Nuevo Testamento. " +
                "Los selectores de libros mostrarán solo sus 27 libros."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
        composeRule.onNodeWithText("Usar Reina Valera 1858").assertIsDisplayed()
        composeRule.onNodeWithText("Tu lectura pasará a Mateo 1.").assertDoesNotExist()
    }

    @Test
    fun saysTheReadingMovesWhenItDoes() {
        show(moves = true)

        composeRule.onNodeWithText("Tu lectura pasará a Mateo 1.").assertIsDisplayed()
    }

    @Test
    fun cancelDismissesAndConfirmConfirms() {
        show(moves = false)

        composeRule.onNodeWithTag(NT_DIALOG_CANCEL_TAG).performClick()
        assertEquals(1, dismisses)
        assertEquals(0, confirms)

        composeRule.onNodeWithTag(NT_DIALOG_CONFIRM_TAG).performClick()
        assertEquals(1, confirms)
    }
}
