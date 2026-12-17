package io.github.gamug.evangeliza.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.versions.InstalledVersion
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val LONG_NOTE =
    "Primera línea inventada de la licencia.\n" +
        "Segunda línea inventada.\n" +
        "Tercera línea inventada con contacto: alguien@ejemplo.invalid\n" +
        "Cuarta línea inventada."

/** S-18 over a state held by the test; no real text of any license is used. */
class VersionsScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val versions = listOf(
        installed("rvg_2004", "Versión inventada uno", Coverage.FULL, LONG_NOTE),
        installed("rv_1909", "Versión inventada dos", Coverage.FULL, "Nota inventada dos."),
        installed("rv_1858", "Versión inventada tres", Coverage.NEW_TESTAMENT, "Nota tres.")
    )
    private val notices = Channel<VersionNotice>(Channel.BUFFERED)
    private var state by mutableStateOf(VersionsUiState())
    private var selected = mutableListOf<String>()
    private var retries = 0
    private var reloads = 0
    private var backs = 0
    private var confirms = 0
    private var dismisses = 0

    private fun installed(code: String, name: String, coverage: Coverage, note: String) =
        InstalledVersion(VersionInfo(code, name, coverage), note)

    @Before
    fun setUp() {
        state = VersionsUiState(versions = versions, activeCode = "rv_1909")
        composeRule.setContent {
            EvangelizaTheme {
                VersionsScreen(
                    state = state,
                    actions = VersionsActions(
                        onBack = { backs++ },
                        onSelect = { selected.add(it) },
                        onRetry = { retries++ },
                        onReload = { reloads++ },
                        onConfirm = { confirms++ },
                        onDismiss = { dismisses++ }
                    ),
                    notices = notices.receiveAsFlow()
                )
            }
        }
    }

    @Test
    fun showsThreeRowsWithTheirNotesInFull() {
        versions.forEach {
            composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + it.info.code).assertExists()
        }
        composeRule.onNodeWithText("Versión de la Biblia").assertIsDisplayed()
        composeRule.onNodeWithText("Solo Nuevo Testamento").assertExists()

        val note = composeRule.onNodeWithText(LONG_NOTE, useUnmergedTree = true)
        note.performScrollTo().assertTextEquals(LONG_NOTE)
        val layouts = mutableListOf<TextLayoutResult>()
        val read = note.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
            .action?.invoke(layouts)
        assertEquals(true, read)
        assertTrue(layouts.single().lineCount >= 4)
        assertFalse(layouts.single().didOverflowHeight)
        composeRule.onNodeWithText("Nota inventada dos.", useUnmergedTree = true).assertExists()
    }

    @Test
    fun theActiveRowIsTheOnlySelectedOne() {
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1909").assertIsSelected()
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rvg_2004").assertIsNotSelected()
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1858").assertIsNotSelected()
    }

    @Test
    fun tappingARowAsksForThatVersion() {
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rvg_2004").performClick()

        assertEquals(listOf("rvg_2004"), selected)
    }

    @Test
    fun aSwitchUnderWayShowsTheSpinnerAndDisablesTheRows() {
        composeRule.onNodeWithText("Cargando…").assertDoesNotExist()
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1858").assertIsEnabled()

        composeRule.runOnUiThread {
            state = state.copy(loadingCode = "rv_1858", showSpinner = true)
        }

        composeRule.onNodeWithText("Cargando…", useUnmergedTree = true).assertExists()
        versions.forEach {
            composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + it.info.code).assertIsNotEnabled()
        }
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1909").assertIsSelected()
    }

    @Test
    fun aFailedSwitchShowsTheNoticeAndRetryAsksAgain() {
        notices.trySend(VersionNotice.Failed)

        composeRule.onNodeWithText("No se pudo cargar esta versión").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()
        composeRule.waitForIdle()

        assertEquals(1, retries)
    }

    @Test
    fun aSwitchShowsTheNameOfTheVersion() {
        notices.trySend(VersionNotice.Switched("Versión inventada dos"))

        composeRule.onNodeWithText("Ahora lees en Versión inventada dos").assertIsDisplayed()
    }

    @Test
    fun aListThatCannotBeReadShowsTheBlockAndReloads() {
        composeRule.runOnUiThread {
            state = VersionsUiState(listFailed = true)
        }

        composeRule.onNodeWithText("No se pudieron cargar las versiones").assertIsDisplayed()
        composeRule.onNodeWithText("Inténtalo de nuevo.").assertIsDisplayed()
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1909").assertDoesNotExist()
        composeRule.onNodeWithText("Reintentar").performClick()
        composeRule.waitForIdle()

        assertEquals(1, reloads)
    }

    @Test
    fun theBackButtonReturns() {
        composeRule.onNodeWithTag(VERSIONS_BACK_TAG).performClick()

        assertEquals(1, backs)
    }

    @Test
    fun theDialogInTheStateAsksAndItsButtonsReportBack() {
        composeRule.runOnUiThread {
            state = state.copy(dialog = NewTestamentDialog("rv_1858", moves = true))
        }

        composeRule.onNodeWithText("Tu lectura pasará a Mateo 1.").assertIsDisplayed()
        composeRule.onNodeWithTag(NT_DIALOG_CANCEL_TAG).performClick()
        composeRule.onNodeWithTag(NT_DIALOG_CONFIRM_TAG).performClick()

        assertEquals(1, dismisses)
        assertEquals(1, confirms)
    }
}
