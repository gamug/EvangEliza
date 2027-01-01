package io.github.gamug.evangeliza.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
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
import io.github.gamug.evangeliza.ui.settings.AI_SETTINGS_TAG
import io.github.gamug.evangeliza.ui.settings.PRIVACY_SETTINGS_TAG
import io.github.gamug.evangeliza.ui.settings.SETTINGS_AI_ROW_TAG
import io.github.gamug.evangeliza.ui.settings.SETTINGS_PRIVACY_ROW_TAG
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val OPEN_AI_AGAIN = "Abrir ajustes de IA"
private const val BACK_TO_AJUSTES = "Volver a Ajustes"
private const val BACK_TO_CHARLAR = "Volver a Charlar"

/** A stub chat (not the real Charlar screen) that only asks the shell to open the AI settings. */
private object ChatThatOpensAiAgain : CharlarScreens {
    @Composable
    override fun Chat(navigation: CharlarNavigation) {
        Column(Modifier.fillMaxSize().testTag(TopLevelTab.Charlar.screenTag)) {
            Button(onClick = { navigation.openAiSettings(true) }) { Text(OPEN_AI_AGAIN) }
        }
    }
}

/**
 * Regression guards (WI-051): system Back from an IA or Privacidad page that was left with its
 * button and opened again returns to the Ajustes list, and then to Leer; IA opened from Charlar
 * returns to the chat.
 */
class SettingsReopenBackTest {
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
                        charlar = ChatThatOpensAiAgain,
                        ajustes = rememberAjustesScreens(container)
                    )
                )
            }
        }
    }

    private fun openLeaveReopen(rowTag: String, pageTag: String) {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(rowTag).performClick()
        composeRule.onNodeWithTag(pageTag).assertExists()
        composeRule.onNodeWithContentDescription(BACK_TO_AJUSTES).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(rowTag).performClick()
        composeRule.onNodeWithTag(pageTag).assertExists()
    }

    private fun assertListShown() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
    }

    @Test
    fun backFromAReopenedIaPageShowsTheList() {
        openLeaveReopen(SETTINGS_AI_ROW_TAG, AI_SETTINGS_TAG)

        pressBack()

        assertListShown()
    }

    @Test
    fun backFromAReopenedPrivacyPageShowsTheList() {
        openLeaveReopen(SETTINGS_PRIVACY_ROW_TAG, PRIVACY_SETTINGS_TAG)

        pressBack()

        assertListShown()
    }

    @Test
    fun backFromTheListAfterAReopenedPageGoesToLeer() {
        openLeaveReopen(SETTINGS_AI_ROW_TAG, AI_SETTINGS_TAG)
        pressBack()
        assertListShown()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsSelected()
    }

    @Test
    fun backFromAReopenedIaPageOpenedInCharlarShowsTheChat() {
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithText(OPEN_AI_AGAIN).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()
        composeRule.onNodeWithContentDescription(BACK_TO_CHARLAR).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(OPEN_AI_AGAIN).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.screenTag).assertExists()
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }
}
