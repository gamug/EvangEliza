package io.github.gamug.evangeliza.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.chats.DELETE_CANCEL_TAG
import io.github.gamug.evangeliza.ui.chats.DELETE_CONFIRM_TAG
import io.github.gamug.evangeliza.ui.chats.DELETE_DIALOG_TAG
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val THREE = 3
private const val WAIT_MILLIS = 5_000L

/** S-22, Ajustes > Privacidad, drawn from a state (WI-032, AC-FR034-01, AC-FR035-01, AC-FR035-03). */
class PrivacySettingsScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val state = mutableStateOf(PrivacyState(chats = PrivacyChats.Counted(THREE)))
    private val events = Channel<PrivacyEvent>(Channel.BUFFERED)
    private var backs = 0
    private var asks = 0
    private var retries = 0
    private var cancelled = 0
    private var confirmed = 0
    private val switched = mutableListOf<Boolean>()

    private fun show() {
        composeRule.setContent {
            EvangelizaTheme {
                PrivacySettingsScreen(
                    state = state.value,
                    actions = PrivacyActions(
                        onBack = { backs++ },
                        onSaving = { switched.add(it) },
                        onAsk = { asks++ },
                        onCancel = { cancelled++ },
                        onConfirm = { confirmed++ },
                        onRetry = { retries++ }
                    ),
                    events = events.receiveAsFlow()
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theCardAndTheTwoHeadingsShowWithoutThePredicaSentence() {
        show()

        composeRule.onNodeWithText("Privacidad").assertIsDisplayed()
        composeRule.onNodeWithText("Tus datos").assertIsDisplayed()
        composeRule.onNodeWithText("Chats").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Tus marcadores, resaltados, notas, chats y ajustes se guardan solo en este " +
                "dispositivo."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("No necesitas una cuenta.").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Tu pregunta y los versículos que la app encuentre se envían al proveedor de IA " +
                "elegido en Ajustes > IA."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Tus búsquedas no salen del dispositivo.").assertIsDisplayed()
        // Until WI-050 (answers 49 and 52) the page leaves this sentence out.
        composeRule.onAllNodesWithText("prédica", substring = true, ignoreCase = true)
            .assertCountEquals(0)
        composeRule.onAllNodesWithText("mensajes que elijas", substring = true)
            .assertCountEquals(0)
    }

    @Test
    fun theSwitchIsOnWithItsLineAndATapAsksForTheOtherValue() {
        show()

        composeRule.onNodeWithText("Guarda tus chats en este dispositivo.").assertIsDisplayed()
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        ).assertIsEnabled().performClick()

        assertEquals(listOf(false), switched)
    }

    @Test
    fun theSwitchOffSaysNewChatsAreNotSavedAndBorrarTodoStaysOn() {
        state.value = PrivacyState(saving = false, chats = PrivacyChats.Counted(THREE))
        show()

        composeRule.onNodeWithText("Los chats nuevos no se guardarán.").assertIsDisplayed()
        composeRule.onNodeWithTag(PRIVACY_DELETE_ALL_TAG).assertIsEnabled()
    }

    @Test
    fun borrarTodoCountsTheChatsAndAsks() {
        show()

        composeRule.onNodeWithText("Borra los 3 chats guardados.").assertIsDisplayed()
        composeRule.onNodeWithTag(PRIVACY_DELETE_ALL_TAG).assertIsEnabled().performClick()

        assertEquals(1, asks)
    }

    @Test
    fun oneChatUsesTheSingularLine() {
        state.value = PrivacyState(chats = PrivacyChats.Counted(1))
        show()

        composeRule.onNodeWithText("Borra el chat guardado.").assertIsDisplayed()
    }

    @Test
    fun noChatsSaysSoAndTurnsBorrarTodoOff() {
        state.value = PrivacyState(chats = PrivacyChats.Counted(0))
        show()

        composeRule.onNodeWithText("No hay chats guardados.").assertIsDisplayed()
        composeRule.onNodeWithTag(PRIVACY_DELETE_ALL_TAG).assertIsNotEnabled().performClick()

        assertEquals(0, asks)
    }

    @Test
    fun whileTheCountIsReadAndAfterAFailedReadBorrarTodoIsOffWithoutACount() {
        state.value = PrivacyState(chats = PrivacyChats.Reading)
        show()
        composeRule.onNodeWithTag(PRIVACY_DELETE_ALL_TAG).assertIsNotEnabled()
        composeRule.onAllNodesWithText("chats guardados", substring = true).assertCountEquals(0)

        state.value = PrivacyState(chats = PrivacyChats.Failed)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(PRIVACY_DELETE_ALL_TAG).assertIsNotEnabled()
        composeRule.onAllNodesWithText("chats guardados", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("No hay chats guardados.").assertCountEquals(0)
    }

    @Test
    fun theQuestionSaysHowManyChatsAndCancelarHasTheFocus() {
        state.value = PrivacyState(chats = PrivacyChats.Counted(THREE), asking = true)
        show()

        composeRule.onNodeWithText("¿Borrar todos los chats?").assertIsDisplayed()
        composeRule.onNodeWithText("Se borrarán 3 chats de este dispositivo. No se puede deshacer.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertIsFocused().performClick()
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()

        assertEquals(1, cancelled)
        assertEquals(1, confirmed)
    }

    @Test
    fun theQuestionOfOneChatUsesTheSingularBody() {
        state.value = PrivacyState(chats = PrivacyChats.Counted(1), asking = true)
        show()

        composeRule.onNodeWithText("Se borrará 1 chat de este dispositivo. No se puede deshacer.")
            .assertIsDisplayed()
    }

    @Test
    fun whileTheDeletionRunsTheDialogStaysWithItsButtonsOff() {
        state.value = PrivacyState(
            chats = PrivacyChats.Counted(THREE),
            asking = true,
            deleting = true
        )
        show()

        composeRule.onNodeWithTag(DELETE_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).assertIsNotEnabled()
    }

    @Test
    fun theEndOfADeletionShowsTheNotice() {
        show()

        events.trySend(PrivacyEvent.Deleted)

        waitForText("Se borraron todos los chats")
        composeRule.onAllNodesWithText("Reintentar").assertCountEquals(0)
    }

    @Test
    fun aFailedDeletionShowsTheNoticeWithReintentarThatCallsRetry() {
        show()

        events.trySend(PrivacyEvent.DeleteFailed)

        waitForText("No se pudo borrar")
        composeRule.onNode(hasText("Reintentar")).performClick()
        composeRule.waitForIdle()

        assertEquals(1, retries)
    }

    @Test
    fun aSwitchThatFailedShowsTheNoticeWithReintentar() {
        show()

        events.trySend(PrivacyEvent.SaveFailed)

        waitForText("No se pudo guardar")
        composeRule.onNode(hasText("Reintentar")).assertIsDisplayed()
    }

    @Test
    fun theBackButtonCallsTheOwner() {
        show()

        composeRule.onNodeWithContentDescription("Volver a Ajustes").performClick()

        assertEquals(1, backs)
    }
}
