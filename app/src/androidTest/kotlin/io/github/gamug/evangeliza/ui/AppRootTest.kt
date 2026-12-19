package io.github.gamug.evangeliza.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.gamug.evangeliza.domain.bible.FirstRunState
import io.github.gamug.evangeliza.domain.bible.ImportProgress
import io.github.gamug.evangeliza.ui.firstrun.FakeBibleImport
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import io.github.gamug.evangeliza.ui.reader.quietTabsCard
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.reader.twoChapterRepository
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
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

    // A live region speaks only when an existing node changes, so the announcer has to survive the end.
    @Test
    fun theAnnouncerStaysTheSameNodeWhenTheImportEnds() {
        val bibleImport = FakeBibleImport(FirstRunState.Running(ImportProgress.Preparing(80)))
        composeRule.mainClock.autoAdvance = false
        show(bibleImport)
        composeRule.mainClock.advanceTimeByFrame()
        val before = announcer().fetchSemanticsNode().id

        bibleImport.state.value = FirstRunState.Done
        composeRule.mainClock.advanceTimeBy(DONE_PAUSE_MILLIS / 2)

        announcer().assertContentDescriptionEquals("Tu Biblia está lista")
        assertEquals(before, announcer().fetchSemanticsNode().id)
    }

    @Test
    fun theReaderTitleTakesFocusAfterTheFirstImport() {
        composeRule.mainClock.autoAdvance = false
        showReader(FakeBibleImport(FirstRunState.Done))
        composeRule.mainClock.advanceTimeBy(DONE_PAUSE_MILLIS * 2)
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertIsFocused()
    }

    @Test
    fun theReaderTitleDoesNotTakeFocusWithoutAnImport() {
        showReader(FakeBibleImport(FirstRunState.NotNeeded))

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertIsNotFocused()
    }

    @Test
    fun theTabsCardShowsAfterTheFirstImport() {
        composeRule.mainClock.autoAdvance = false
        showReader(FakeBibleImport(FirstRunState.Done))
        composeRule.mainClock.advanceTimeBy(DONE_PAUSE_MILLIS * 2)
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithText("Cuatro pestañas").assertIsDisplayed()
        composeRule.onNodeWithText("Entendido").assertIsDisplayed()
    }

    @Test
    fun noTabsCardWithoutAnImport() {
        showReader(FakeBibleImport(FirstRunState.NotNeeded))

        composeRule.onNodeWithText("Cuatro pestañas").assertDoesNotExist()
    }

    private fun showReader(bibleImport: FakeBibleImport) {
        val container = FakeAppContainer(twoChapterRepository())
        composeRule.setContent {
            EvangelizaTheme {
                AppRoot(
                    bibleImport,
                    container.tabsCard,
                    shell = { fromFirstRun ->
                        AppShell(leerScreens = rememberReaderScreens(container, fromFirstRun))
                    }
                )
            }
        }
    }

    @Test
    fun theShellShownCallbackRunsOnceTheShellIsOnScreen() {
        var shown = 0
        composeRule.setContent {
            EvangelizaTheme {
                AppRoot(
                    FakeBibleImport(FirstRunState.NotNeeded),
                    quietTabsCard(),
                    onShellShown = { shown++ },
                    shell = { Text(SHELL) }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SHELL).assertIsDisplayed()
        assertEquals(1, shown)
    }

    private fun announcer() =
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))

    private fun show(bibleImport: FakeBibleImport) {
        composeRule.setContent {
            EvangelizaTheme {
                AppRoot(bibleImport, quietTabsCard(), shell = { Text(SHELL) })
            }
        }
    }

    private companion object {
        const val SHELL = "shell"
    }
}
