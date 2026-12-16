package io.github.gamug.evangeliza.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchShowsLeerPlaceholderInSpanish() {
        composeRule
            .onNode(hasText("Leer") and hasParent(hasTestTag(TopLevelTab.Leer.screenTag)))
            .assertIsDisplayed()
    }

    @Test
    fun selectedTabSurvivesRecreation() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
    }
}
