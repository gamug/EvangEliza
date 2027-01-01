package io.github.gamug.evangeliza.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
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
import io.github.gamug.evangeliza.ui.chats.ChatsHarness
import io.github.gamug.evangeliza.ui.chats.DELETE_CANCEL_TAG
import io.github.gamug.evangeliza.ui.chats.DELETE_CONFIRM_TAG
import io.github.gamug.evangeliza.ui.chats.DELETE_DIALOG_TAG
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val FAITH = "¿Qué es la fe?"
private const val GRACE = "¿Qué es la gracia?"
private const val DELETED = "Se borraron todos los chats"
private const val DELETE_FAILED = "No se pudo borrar"
private const val WAIT_MILLIS = 5_000L

/**
 * Ajustes > Privacidad in the shell with the real Charlar screen over chats in memory: the row, the switch that the
 * drawer shares, Borrar todo and the chat that is open (AC-FR034-01, AC-FR035-01, AC-FR035-03, answers 52 and 89).
 */
class PrivacySettingsFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val harness = ChatsHarness(composeRule)

    @Before
    fun setUp() {
        harness.start()
    }

    // Two saved chats, the second one (GRACE) open in Charlar.
    private fun twoChatsAndTheSecondOpen() {
        harness.ask(FAITH)
        harness.openDrawer()
        composeRule.onNodeWithText("Nuevo chat").performClick()
        harness.ask(GRACE)
    }

    private fun openPrivacy() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        // The tab keeps the page that it showed last.
        if (composeRule.onAllNodesWithTag(PRIVACY_SETTINGS_TAG).fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag(SETTINGS_PRIVACY_ROW_TAG).performClick()
        }
        composeRule.onNodeWithTag(PRIVACY_SETTINGS_TAG).assertIsDisplayed()
    }

    private fun askToDelete() {
        composeRule.onNodeWithTag(PRIVACY_DELETE_ALL_TAG).performClick()
        harness.waitForTag(DELETE_DIALOG_TAG)
    }

    private fun waitUntilTextGone(text: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    private fun assertNoPredicaSentence() {
        composeRule.onAllNodesWithText("prédica", substring = true, ignoreCase = true)
            .assertCountEquals(0)
        composeRule.onAllNodesWithText("mensajes que elijas", substring = true)
            .assertCountEquals(0)
    }

    private fun savedChats() = runBlocking { harness.chats.count() }

    @Test
    fun theRowFollowsIaOpensThePageAndBackReturnsToTheList() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithText("IA").assertExists()
        composeRule.onNodeWithText("Privacidad").assertExists()

        composeRule.onNodeWithTag(SETTINGS_PRIVACY_ROW_TAG).performClick()
        composeRule.onNodeWithTag(PRIVACY_SETTINGS_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
        composeRule.onNodeWithContentDescription("Volver a Ajustes").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
    }

    @Test
    fun systemBackFromThePageReturnsToTheList() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(SETTINGS_PRIVACY_ROW_TAG).performClick()
        composeRule.onNodeWithTag(PRIVACY_SETTINGS_TAG).assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
    }

    @Test
    fun theSentenceAboutAPredicaIsInNeitherPrivacidadNorIa() {
        openPrivacy()
        assertNoPredicaSentence()
        composeRule.onNodeWithContentDescription("Volver a Ajustes").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(SETTINGS_AI_ROW_TAG).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertIsDisplayed()
        assertNoPredicaSentence()
    }

    @Test
    fun borrarTodoCountsDeletesAnnouncesAndStartsANewChatInCharlar() {
        twoChatsAndTheSecondOpen()
        openPrivacy()
        harness.waitForText("Borra los 2 chats guardados.")

        askToDelete()
        composeRule.onNodeWithText("Se borrarán 2 chats de este dispositivo. No se puede deshacer.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).assertIsFocused()
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()

        harness.waitForText(DELETED)
        waitUntilTextGone("¿Borrar todos los chats?")
        harness.waitForText("No hay chats guardados.")
        composeRule.onNodeWithTag(PRIVACY_DELETE_ALL_TAG).assertIsNotEnabled()
        assertEquals(0, savedChats())

        // The chat that was open was saved and is gone: Charlar shows a new, empty chat.
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag(CharlarTags.RESULTS).assertCountEquals(0)
    }

    @Test
    fun cancelarKeepsEveryChat() {
        twoChatsAndTheSecondOpen()
        openPrivacy()
        harness.waitForText("Borra los 2 chats guardados.")

        askToDelete()
        composeRule.onNodeWithTag(DELETE_CANCEL_TAG).performClick()

        waitUntilTextGone("¿Borrar todos los chats?")
        composeRule.onNodeWithText("Borra los 2 chats guardados.").assertIsDisplayed()
        assertEquals(2, savedChats())
    }

    @Test
    fun aFailedDeletionKeepsEveryChatAndReintentarDeletesWithoutAsking() {
        twoChatsAndTheSecondOpen()
        openPrivacy()
        harness.waitForText("Borra los 2 chats guardados.")
        harness.chats.failDelete = true

        askToDelete()
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()

        harness.waitForText(DELETE_FAILED)
        waitUntilTextGone("¿Borrar todos los chats?")
        composeRule.onNodeWithText("Borra los 2 chats guardados.").assertIsDisplayed()
        assertEquals(2, savedChats())

        harness.chats.failDelete = false
        composeRule.onNode(hasText("Reintentar")).performClick()

        harness.waitForText(DELETED)
        assertEquals(0, savedChats())
        composeRule.onAllNodesWithTag(DELETE_DIALOG_TAG).assertCountEquals(0)
    }

    @Test
    fun theSwitchIsTheOneOfTheDrawerAndKeepsTheChats() {
        harness.ask(FAITH)
        openPrivacy()
        harness.waitForText("Borra el chat guardado.")

        composeRule.onNode(isToggleable()).assertIsOn().performClick()

        harness.waitForText("Los chats nuevos no se guardarán.")
        composeRule.onNode(isToggleable()).assertIsOff()
        assertEquals(1, savedChats())
        composeRule.onAllNodesWithTag(DELETE_DIALOG_TAG).assertCountEquals(0)

        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        harness.openDrawer()
        harness.waitForText("Los chats nuevos no se guardarán.")
    }

    @Test
    fun aSwitchThatCannotBeStoredKeepsItsValueAndOffersReintentar() {
        openPrivacy()
        harness.settings.failWrites = true

        composeRule.onNode(isToggleable()).performClick()

        harness.waitForText("No se pudo guardar")
        composeRule.onNode(isToggleable()).assertIsOn()

        harness.settings.failWrites = false
        composeRule.onNode(hasText("Reintentar")).performClick()

        harness.waitForText("Los chats nuevos no se guardarán.")
        composeRule.onNode(isToggleable()).assertIsOff()
    }

    @Test
    fun aChatThatWasNeverSavedStaysOpenAfterBorrarTodo() {
        harness.ask(FAITH)
        openPrivacy()
        composeRule.onNode(isToggleable()).performClick()
        harness.waitForText("Los chats nuevos no se guardarán.")
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        harness.openDrawer()
        composeRule.onNodeWithText("Nuevo chat").performClick()
        harness.ask(GRACE)
        assertEquals(1, savedChats())

        openPrivacy()
        askToDelete()
        composeRule.onNodeWithTag(DELETE_CONFIRM_TAG).performClick()
        harness.waitForText(DELETED)

        assertEquals(0, savedChats())
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag(CharlarTags.RESULTS).assertCountEquals(1)
    }
}
