package io.github.gamug.evangeliza.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 5_000L

/** S-21 with its real view model over memory: every frame of the settings-ai page. */
class AiSettingsScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val fixture = AiSettingsFixture()
    private var backs = 0

    private fun show(keyRejected: Boolean = false, backLabel: Int = R.string.settings_back) {
        val viewModel = fixture.viewModel(keyRejected)
        composeRule.setContent {
            EvangelizaTheme {
                AiSettingsRoute(viewModel, { backs++ }, backLabel, focusKey = keyRejected)
            }
        }
        waitForText("Proveedor")
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun providerTag(code: String) = AI_PROVIDER_TAG_PREFIX + code

    @Test
    fun theDefaultFrameShowsDeepSeekWithTheIncludedKey() {
        show()

        composeRule.onNodeWithTag(providerTag("deepseek")).assertIsSelected()
        composeRule.onNodeWithTag(providerTag("openai")).assertIsNotSelected()
        composeRule.onNodeWithText("Usando la clave incluida").assertExists()
        composeRule.onNodeWithText("Déjalo vacío para usar la clave incluida").assertExists()
        composeRule.onNodeWithTag(AI_SAVE_TAG).assertIsNotEnabled()
        composeRule.onAllNodesWithTag(AI_REMOVE_TAG).assertCountEquals(0)
        composeRule.onNodeWithText("Tu clave de API").assertExists()
        composeRule.onNodeWithText(
            "Tu clave se guarda cifrada en este dispositivo y nunca aparece en los chats " +
                "ni en los registros."
        ).assertExists()
        composeRule.onNodeWithText(
            "Tu pregunta y los versículos que la app encuentre se envían a DeepSeek."
        ).assertExists()
    }

    @Test
    fun nothingShowsBeyondTheTopBarUntilTheFirstReadEnds() {
        val gate = CompletableDeferred<Unit>()
        fixture.settings.gate = gate
        val viewModel = fixture.viewModel()
        composeRule.setContent {
            EvangelizaTheme { AiSettingsRoute(viewModel, {}, R.string.settings_back, false) }
        }

        composeRule.onNodeWithTag(AI_BACK_TAG).assertExists()
        composeRule.onNodeWithText("IA").assertExists()
        composeRule.onAllNodesWithText("Proveedor").assertCountEquals(0)

        gate.complete(Unit)
        waitForText("Proveedor")
    }

    @Test
    fun aSavedOwnKeyShowsUsandoTuClaveAndQuitarMiClave() {
        fixture.keys.keys["deepseek"] = FAKE_SAVED_KEY
        show()

        composeRule.onNodeWithText("Usando tu clave").assertExists()
        composeRule.onNodeWithText("Escribe una clave nueva para reemplazarla").assertExists()
        composeRule.onNodeWithTag(AI_REMOVE_TAG).assertExists()
        // A saved key never comes back to the field.
        composeRule.onAllNodesWithText(FAKE_SAVED_KEY).assertCountEquals(0)
    }

    @Test
    fun chosingAnotherProviderMarksItAndShowsTheNotice() {
        show()

        composeRule.onNodeWithTag(providerTag("gemini")).performClick()
        waitForText("Ahora usas Google Gemini")

        composeRule.onNodeWithTag(providerTag("gemini")).assertIsSelected()
        composeRule.onNodeWithTag(providerTag("deepseek")).assertIsNotSelected()
        composeRule.onNodeWithText("Este proveedor necesita tu clave").assertExists()
        composeRule.onNodeWithText("Escribe tu clave de API").assertExists()
        composeRule.onAllNodesWithText(
            "Déjalo vacío para usar la clave incluida"
        ).assertCountEquals(0)
        composeRule.onNodeWithText(
            "Tu pregunta y los versículos que la app encuentre se envían a Google Gemini."
        ).assertExists()
    }

    @Test
    fun theTypedKeyIsMaskedWithItsLengthSpokenAndTheEyeRevealsIt() {
        show()
        composeRule.onNodeWithTag(AI_KEY_FIELD_TAG).performTextInput(FAKE_TYPED_KEY)

        composeRule.onNodeWithTag(AI_SAVE_TAG).assertIsEnabled()
        composeRule.onAllNodesWithText(FAKE_TYPED_KEY).assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Tu clave de API, 14 caracteres").assertExists()
        composeRule.onNodeWithTag(AI_REVEAL_TAG).assertIsOff()
        composeRule.onNodeWithContentDescription("Mostrar clave").assertExists()

        composeRule.onNodeWithTag(AI_REVEAL_TAG).performClick()

        composeRule.onNodeWithTag(AI_REVEAL_TAG).assertIsOn()
        composeRule.onNodeWithContentDescription("Ocultar clave").assertExists()
        composeRule.onNodeWithText(FAKE_TYPED_KEY).assertExists()
    }

    @Test
    fun savingTheKeyShowsTheNoticeClearsTheFieldAndMasksItAgain() {
        show()
        composeRule.onNodeWithTag(AI_KEY_FIELD_TAG).performTextInput(FAKE_TYPED_KEY)
        composeRule.onNodeWithTag(AI_REVEAL_TAG).performClick()

        composeRule.onNodeWithTag(AI_SAVE_TAG).performClick()
        waitForText("Clave guardada")

        composeRule.onNodeWithText("Usando tu clave").assertExists()
        composeRule.onAllNodesWithText(FAKE_TYPED_KEY).assertCountEquals(0)
        composeRule.onNodeWithTag(AI_REVEAL_TAG).assertIsOff()
        composeRule.onNodeWithTag(AI_SAVE_TAG).assertIsNotEnabled()
        assertEquals(FAKE_TYPED_KEY, fixture.keys.keys["deepseek"])
    }

    @Test
    fun removingAsksFirstFocusesCancelarAndKeepsTheKeyOnCancel() {
        fixture.keys.keys["deepseek"] = FAKE_SAVED_KEY
        show()

        composeRule.onNodeWithTag(AI_REMOVE_TAG).performClick()

        composeRule.onNodeWithText("¿Quitar tu clave?").assertExists()
        composeRule.onNodeWithText(
            "Se borrará tu clave de este dispositivo y se usará la clave incluida."
        ).assertExists()
        composeRule.onNodeWithTag(AI_DIALOG_CANCEL_TAG).assertIsFocused()

        composeRule.onNodeWithTag(AI_DIALOG_CANCEL_TAG).performClick()

        composeRule.onAllNodesWithTag(AI_DIALOG_TAG).assertCountEquals(0)
        composeRule.onNodeWithText("Usando tu clave").assertExists()
        assertEquals(FAKE_SAVED_KEY, fixture.keys.keys["deepseek"])
    }

    @Test
    fun removingConfirmsWithTheStatusLineAndNoNotice() {
        fixture.keys.keys["deepseek"] = FAKE_SAVED_KEY
        show()

        composeRule.onNodeWithTag(AI_REMOVE_TAG).performClick()
        composeRule.onNodeWithTag(AI_DIALOG_CONFIRM_TAG).performClick()
        waitForText("Usando la clave incluida")

        composeRule.onAllNodesWithTag(AI_REMOVE_TAG).assertCountEquals(0)
        composeRule.onAllNodesWithText("Clave guardada").assertCountEquals(0)
        composeRule.onAllNodesWithText("No se pudo guardar").assertCountEquals(0)
        assertFalse(fixture.keys.keys.containsKey("deepseek"))
    }

    @Test
    fun theRemoveDialogOfAProviderWithoutAnIncludedKeySaysItNeedsTheKey() {
        fixture.choose("openai")
        fixture.keys.keys["openai"] = FAKE_SAVED_KEY
        show()

        composeRule.onNodeWithTag(AI_REMOVE_TAG).performClick()

        composeRule.onNodeWithText(
            "Se borrará tu clave de este dispositivo. Este proveedor necesita tu clave."
        ).assertExists()
        composeRule.onNodeWithTag(AI_DIALOG_CONFIRM_TAG).performClick()
        waitForText("Este proveedor necesita tu clave")
    }

    @Test
    fun arrivingFromARejectedKeyShowsTheBannerAndFocusesTheField() {
        show(keyRejected = true)

        composeRule.onNodeWithTag(AI_BANNER_TAG).assertExists()
        composeRule.onNodeWithText("El proveedor rechazó la clave").assertExists()
        composeRule.onNodeWithText("Revisa tu clave o vuelve a la clave incluida.").assertExists()
        composeRule.onNodeWithTag(AI_KEY_FIELD_TAG).assertIsFocused()
    }

    @Test
    fun theBannerOfAProviderWithoutAnIncludedKeyOnlyAsksToCheckTheKey() {
        fixture.choose("openai")
        show(keyRejected = true)

        composeRule.onNodeWithText("Revisa tu clave.").assertExists()
        composeRule.onAllNodesWithText("Revisa tu clave o vuelve a la clave incluida.")
            .assertCountEquals(0)
    }

    @Test
    fun theBannerGoesAfterTheKeyIsSaved() {
        show(keyRejected = true)
        composeRule.onNodeWithTag(AI_KEY_FIELD_TAG).performTextInput(FAKE_TYPED_KEY)

        composeRule.onNodeWithTag(AI_SAVE_TAG).performClick()
        waitForText("Clave guardada")

        composeRule.onAllNodesWithTag(AI_BANNER_TAG).assertCountEquals(0)
    }

    @Test
    fun aFailedProviderSaveKeepsTheMarkAndOffersReintentar() {
        show()
        fixture.settings.failWrites = true

        composeRule.onNodeWithTag(providerTag("gemini")).performClick()
        waitForText("No se pudo guardar")

        composeRule.onNodeWithTag(providerTag("deepseek")).assertIsSelected()
        composeRule.onNodeWithText("Reintentar").assertExists()

        fixture.settings.failWrites = false
        composeRule.onNodeWithText("Reintentar").performClick()
        waitForText("Este proveedor necesita tu clave")

        composeRule.onNodeWithTag(providerTag("gemini")).assertIsSelected()
    }

    @Test
    fun aMissingKeyShowsTheNeedsKeyLineWithAnEmptyField() {
        fixture.choose("openai")
        show()

        composeRule.onNodeWithText("Este proveedor necesita tu clave").assertExists()
        composeRule.onNodeWithText("Escribe tu clave de API").assertExists()
        composeRule.onAllNodesWithText(
            "Déjalo vacío para usar la clave incluida"
        ).assertCountEquals(0)
        composeRule.onAllNodesWithTag(AI_REMOVE_TAG).assertCountEquals(0)
    }

    @Test
    fun anUnreadableKeyShowsTheSameLineAndStillOffersQuitarMiClave() {
        fixture.keys.keys["deepseek"] = FAKE_SAVED_KEY
        fixture.keys.unreadable.add("deepseek")
        show()

        composeRule.onNodeWithText("Este proveedor necesita tu clave").assertExists()
        composeRule.onNodeWithText("Escribe tu clave de API").assertExists()
        composeRule.onAllNodesWithText(
            "Déjalo vacío para usar la clave incluida"
        ).assertCountEquals(0)
        composeRule.onNodeWithTag(AI_REMOVE_TAG).assertExists()
        composeRule.onAllNodesWithText(FAKE_SAVED_KEY).assertCountEquals(0)
    }

    @Test
    fun aProviderThatCannotBeReadMarksNoneAndDisablesTheKeyControls() {
        fixture.settings.failReads = true
        show()

        ProviderPresets.all.forEach {
            composeRule.onNodeWithTag(providerTag(it.code)).assertIsNotSelected()
        }
        composeRule.onAllNodesWithTag(AI_STATUS_TAG).assertCountEquals(0)
        composeRule.onNodeWithTag(AI_KEY_FIELD_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(AI_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(AI_REVEAL_TAG).assertIsNotEnabled()

        fixture.settings.failReads = false
        composeRule.onNodeWithTag(providerTag("openai")).performClick()
        waitForText("Ahora usas OpenAI")

        composeRule.onNodeWithTag(providerTag("openai")).assertIsSelected()
        composeRule.onNodeWithTag(AI_KEY_FIELD_TAG).assertIsEnabled()
    }

    @Test
    fun noFrameShowsAUrlOrAModelInItsTextOrSemantics() {
        show()
        ProviderPresets.all.forEach { preset ->
            composeRule.onNodeWithTag(providerTag(preset.code)).performClick()
            composeRule.waitForIdle()
            val tree = composeRule.onRoot(useUnmergedTree = true).printToString(Int.MAX_VALUE)
            assertFalse(preset.url, preset.url in tree)
            assertFalse(preset.model, preset.model in tree)
            assertFalse("a web address in the tree of ${preset.code}", "http" in tree)
        }
    }

    @Test
    fun backCallsTheOwner() {
        show()

        composeRule.onNodeWithContentDescription("Volver a Ajustes").performClick()

        assertEquals(1, backs)
    }
}
