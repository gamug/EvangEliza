package io.github.gamug.evangeliza.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.navigation.CharlarNavigation
import io.github.gamug.evangeliza.ui.navigation.CharlarScreens
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.reader.twoChapterRepository
import io.github.gamug.evangeliza.ui.settings.AI_BACK_TAG
import io.github.gamug.evangeliza.ui.settings.AI_BANNER_TAG
import io.github.gamug.evangeliza.ui.settings.AI_KEY_FIELD_TAG
import io.github.gamug.evangeliza.ui.settings.AI_SETTINGS_TAG
import io.github.gamug.evangeliza.ui.settings.SETTINGS_AI_ROW_TAG
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val OPEN_AI = "Abrir ajustes de IA"

/** A chat that only asks the shell to open the AI settings. */
private object ChatThatOpensAi : CharlarScreens {
    @Composable
    override fun Chat(navigation: CharlarNavigation) {
        Column(Modifier.fillMaxSize().testTag(TopLevelTab.Charlar.screenTag)) {
            Button(onClick = { navigation.openAiSettings(true) }) { Text(OPEN_AI) }
        }
    }
}

/** The shell with the real Ajustes screens: the IA row, the route and the way back (US-006). */
class AiSettingsNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        val container = FakeAppContainer(twoChapterRepository())
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(
                    leerScreens = rememberReaderScreens(container, focusTitle = false),
                    otherScreens = OtherTabScreens(
                        charlar = ChatThatOpensAi,
                        ajustes = rememberAjustesScreens(container)
                    )
                )
            }
        }
    }

    @Test
    fun theIaRowFollowsLecturaAndOpensThePageWithBackToAjustes() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithText("IA").assertExists()

        composeRule.onNodeWithTag(SETTINGS_AI_ROW_TAG).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
        composeRule.onAllNodesWithTag(AI_BANNER_TAG).assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Volver a Ajustes").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
    }

    @Test
    fun systemBackFromThePageReturnsToTheList() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(SETTINGS_AI_ROW_TAG).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
    }

    @Test
    fun aRejectedKeyOpensThePageFromCharlarWithTheBannerAndFocus() {
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithText(OPEN_AI).performClick()

        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(AI_BANNER_TAG).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("El proveedor rechazó la clave").assertExists()
        composeRule.onNodeWithTag(AI_KEY_FIELD_TAG).assertIsFocused()
    }

    @Test
    fun backFromThePageOpenedInCharlarReturnsToTheChat() {
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithText(OPEN_AI).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()
        composeRule.onNodeWithContentDescription("Volver a Charlar").assertExists()

        composeRule.onNodeWithTag(AI_BACK_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.screenTag).assertExists()
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
    }

    @Test
    fun systemBackFromThePageOpenedInCharlarReturnsToTheChat() {
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithText(OPEN_AI).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.screenTag).assertExists()
    }

    @Test
    fun afterATabChangeTheWayBackFromThePageStillReachesTheChat() {
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithText(OPEN_AI).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()

        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.waitForIdle()

        // The tab returns either to the chat or to the page saved above it; back leads to the chat.
        val onPage = composeRule.onAllNodesWithTag(
            AI_SETTINGS_TAG
        ).fetchSemanticsNodes().isNotEmpty()
        if (onPage) {
            composeRule.onNodeWithContentDescription("Volver a Charlar").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag(TopLevelTab.Charlar.screenTag).assertExists()
    }

    @Test
    fun thePageSurvivesATabChangeFromAjustes() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(SETTINGS_AI_ROW_TAG).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()

        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
        composeRule.onNodeWithContentDescription("Volver a Ajustes").assertExists()
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val WAIT_MILLIS = 5_000L
    }
}
