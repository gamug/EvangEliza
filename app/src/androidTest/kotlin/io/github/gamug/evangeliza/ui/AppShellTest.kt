package io.github.gamug.evangeliza.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AppShellTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(tabContent = { CounterTab(it) })
            }
        }
    }

    @Test
    fun startsOnLeerWithOnlyLeerSelected() {
        assertOnlySelected(TopLevelTab.Leer)
    }

    @Test
    fun eachTabShowsItsScreenAndIsTheOnlySelected() {
        TopLevelTab.entries.forEach { tab ->
            select(tab)

            assertShown(tab)
        }
    }

    @Test
    fun backAtTabRootGoesToLeer() {
        listOf(TopLevelTab.Buscar, TopLevelTab.Argumentar, TopLevelTab.Ajustes).forEach { tab ->
            select(tab)

            pressBack()

            assertShown(TopLevelTab.Leer)
        }
    }

    @Test
    fun backAfterTwoTabsGoesToLeerNotPreviousTab() {
        select(TopLevelTab.Buscar)
        select(TopLevelTab.Argumentar)

        pressBack()

        assertShown(TopLevelTab.Leer)
    }

    @Test
    fun atLeerRootBackLeavesTheApp() {
        assertBackNotHandled()

        select(TopLevelTab.Buscar)
        pressBack()

        assertShown(TopLevelTab.Leer)
        assertBackNotHandled()
    }

    @Test
    fun switchingTabsKeepsTabState() {
        select(TopLevelTab.Buscar)
        clickCounterTwice(TopLevelTab.Buscar)

        select(TopLevelTab.Leer)
        select(TopLevelTab.Buscar)

        assertCount(TopLevelTab.Buscar, expected = 2)
    }

    @Test
    fun backFromTabThenReturn() {
        select(TopLevelTab.Buscar)
        clickCounterTwice(TopLevelTab.Buscar)

        pressBack()
        assertShown(TopLevelTab.Leer)
        select(TopLevelTab.Buscar)

        assertCount(TopLevelTab.Buscar, expected = 2)
    }

    @Test
    fun reselectingCurrentTabDoesNothing() {
        select(TopLevelTab.Buscar)
        clickCounterTwice(TopLevelTab.Buscar)

        select(TopLevelTab.Buscar)

        assertCount(TopLevelTab.Buscar, expected = 2)
        pressBack()
        assertShown(TopLevelTab.Leer)
    }

    private fun select(tab: TopLevelTab) {
        composeRule.onNodeWithTag(tab.tabTag).performClick()
        composeRule.waitForIdle()
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    private fun clickCounterTwice(tab: TopLevelTab) {
        repeat(times = 2) { composeRule.onNodeWithTag(counterTag(tab)).performClick() }
    }

    private fun assertCount(tab: TopLevelTab, expected: Int) {
        composeRule.onNodeWithTag(counterTag(tab)).assertTextEquals("n=$expected")
    }

    private fun assertShown(tab: TopLevelTab) {
        composeRule.onNodeWithTag(tab.screenTag).assertIsDisplayed()
        assertOnlySelected(tab)
    }

    private fun assertOnlySelected(selected: TopLevelTab) {
        TopLevelTab.entries.forEach { tab ->
            val node = composeRule.onNodeWithTag(tab.tabTag)
            if (tab == selected) node.assertIsSelected() else node.assertIsNotSelected()
        }
    }

    private fun assertBackNotHandled() {
        val handled = composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks()
        }
        assertFalse(handled)
    }
}

private fun counterTag(tab: TopLevelTab) = "counter_${tab.route}"

@Composable
private fun CounterTab(tab: TopLevelTab) {
    var count by rememberSaveable { mutableIntStateOf(0) }
    Box(modifier = Modifier.testTag(tab.screenTag)) {
        Text(
            text = "n=$count",
            modifier = Modifier
                .testTag(counterTag(tab))
                .clickable { count++ }
        )
    }
}
