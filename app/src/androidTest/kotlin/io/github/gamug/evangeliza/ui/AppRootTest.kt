package io.github.gamug.evangeliza.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.gamug.evangeliza.domain.bible.FirstRunState
import io.github.gamug.evangeliza.domain.bible.ImportProgress
import io.github.gamug.evangeliza.ui.firstrun.FakeBibleImport
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Rule
import org.junit.Test

class AppRootTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun checkingShowsNeitherTheImportNorTheApp() {
        show(FakeBibleImport(FirstRunState.Checking))

        composeRule.onNodeWithText(SHELL).assertDoesNotExist()
        composeRule.onNodeWithText("Evangeliza").assertDoesNotExist()
    }

    @Test
    fun noImportNeededShowsTheAppAtOnce() {
        show(FakeBibleImport(FirstRunState.NotNeeded))

        composeRule.onNodeWithText(SHELL).assertIsDisplayed()
    }

    @Test
    fun runningImportShowsTheFirstRunScreen() {
        show(FakeBibleImport(FirstRunState.Running(ImportProgress.Copying(35))))

        composeRule.onNodeWithText("Preparando tu Biblia").assertIsDisplayed()
        composeRule.onNodeWithText(SHELL).assertDoesNotExist()
    }

    @Test
    fun doneShowsTheAppAfterAShortPause() {
        composeRule.mainClock.autoAdvance = false
        show(FakeBibleImport(FirstRunState.Done))
        composeRule.mainClock.advanceTimeBy(DONE_PAUSE_MILLIS / 2)

        composeRule.onNodeWithText("Tu Biblia está lista").assertExists()
        composeRule.onNodeWithText(SHELL).assertDoesNotExist()

        composeRule.mainClock.advanceTimeBy(DONE_PAUSE_MILLIS)

        composeRule.onNodeWithText(SHELL).assertIsDisplayed()
    }

    private fun show(bibleImport: FakeBibleImport) {
        composeRule.setContent {
            EvangelizaTheme {
                AppRoot(bibleImport, shell = { Text(SHELL) })
            }
        }
    }

    private companion object {
        const val SHELL = "shell"
    }
}
