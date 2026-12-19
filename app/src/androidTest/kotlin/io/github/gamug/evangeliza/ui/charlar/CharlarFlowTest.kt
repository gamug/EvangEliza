package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.reader.twoChapterRepository
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 5_000L

/** The shell with the real Charlar screen over the real router and a fake Bible (AC-FR015-01, AC-FR049-01). */
class CharlarFlowTest {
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
                        charlar = rememberCharlarScreens(container),
                        ajustes = rememberAjustesScreens(container)
                    )
                )
            }
        }
    }

    private fun search(text: String) {
        composeRule.onNodeWithTag(TopLevelTab.Argumentar.tabTag).performClick()
        composeRule.onNodeWithTag(CharlarTags.FIELD).performTextInput(text)
        composeRule.onNodeWithTag(CharlarTags.SEND).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(CharlarTags.RESULTS).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun aSearchShowsTheBubbleAndTheCards() {
        search("inventada")

        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertExists()
        composeRule.onNodeWithText("Resultados · Reina Valera Gómez 2004").assertExists()
        composeRule.onNodeWithTag(CharlarTags.card(VerseId(1, 1, 1))).assertExists()
    }

    @Test
    fun theChatSurvivesAChangeOfTab() {
        search("inventada")

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(TopLevelTab.Argumentar.tabTag).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertExists()
        composeRule.onNodeWithTag(CharlarTags.RESULTS).assertExists()
    }
}
