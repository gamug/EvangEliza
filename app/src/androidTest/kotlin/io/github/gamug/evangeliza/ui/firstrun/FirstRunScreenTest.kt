package io.github.gamug.evangeliza.ui.firstrun

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.FirstRunState
import io.github.gamug.evangeliza.domain.bible.ImportProgress
import io.github.gamug.evangeliza.ui.reader.quietTabsCard
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FirstRunScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val bibleImport = FakeBibleImport(running(ImportProgress.Copying(35)))

    @Test
    fun copyingShowsStepOneWithItsPercent() {
        show()

        assertText("Evangeliza")
        assertText("Preparando tu Biblia")
        assertText("Solo ocurre la primera vez y no necesita internet.")
        step("Copiando el texto").assertIsSelected()
        step("Preparando el índice").assertIsNotCurrent()
        assertText("Paso 1 de 2 · 35 %")
        assertBar(0.35f)
    }

    @Test
    fun preparingShowsStepTwo() {
        show()

        set(running(ImportProgress.Preparing(80)))

        step("Preparando el índice").assertIsSelected()
        step("Copiando el texto").assertIsNotCurrent()
        assertText("Paso 2 de 2 · 80 %")
        assertBar(0.8f)
    }

    @Test
    fun noSpaceErrorShowsItsReason() {
        show()

        set(FirstRunState.Failed(ErrorCode.STORAGE_FULL))

        assertErrorBanner()
        assertText("Motivo: no hay espacio suficiente en el dispositivo.")
        composeRule.onNodeWithContentDescription(BAR).assertDoesNotExist()
    }

    @Test
    fun damagedDataErrorShowsItsReason() {
        show()

        set(FirstRunState.Failed(ErrorCode.DATA_DAMAGED))

        assertErrorBanner()
        assertText("Motivo: los datos de la Biblia de la app están dañados. Reinstala la app.")
    }

    @Test
    fun otherErrorsShowNoReasonLine() {
        show()

        listOf(ErrorCode.TIMEOUT, ErrorCode.STORAGE, ErrorCode.UNKNOWN).forEach { code ->
            set(FirstRunState.Failed(code))

            assertErrorBanner()
            composeRule.onNodeWithText("Motivo:", substring = true).assertDoesNotExist()
        }
    }

    @Test
    fun reintentarAsksForARetry() {
        show()
        set(FirstRunState.Failed(ErrorCode.STORAGE_FULL))

        composeRule.onNodeWithText("Reintentar").performScrollTo().performClick()

        composeRule.runOnIdle { assertEquals(1, bibleImport.retries) }
    }

    @Test
    fun doneShowsTheReadyTitleAndAFullBar() {
        show()

        set(FirstRunState.Done)

        assertText("Tu Biblia está lista")
        composeRule.onNodeWithText("Preparando tu Biblia").assertDoesNotExist()
        step("Preparando el índice").assertIsNotCurrent()
        assertText("Paso 2 de 2 · 100 %")
        assertBar(1f)
    }

    @Test
    fun announcesStepsAndQuarterMarks() {
        show()
        assertAnnounced("Paso 1 de 2 · 25 %")

        set(running(ImportProgress.Copying(10)))
        assertAnnounced("Copiando el texto")

        set(running(ImportProgress.Copying(76)))
        assertAnnounced("Paso 1 de 2 · 75 %")

        set(running(ImportProgress.Preparing(80)))
        assertAnnounced("Preparando el índice")
    }

    @Test
    fun atDoubleFontSizeTheRetryButtonIsReachedByScrolling() {
        var retries = 0
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                EvangelizaTheme {
                    Box(modifier = Modifier.size(width = 320.dp, height = 400.dp)) {
                        FirstRunScreen(
                            state = FirstRunUiState.Failed(FirstRunFailure.Damaged),
                            onRetry = { retries++ }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("Reintentar").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(1, retries)
    }

    private fun show() {
        val viewModel = FirstRunViewModel(bibleImport, quietTabsCard())
        composeRule.setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            EvangelizaTheme {
                (state as? FirstRunUiState.Screen)?.let {
                    FirstRunScreen(state = it, onRetry = viewModel::retry)
                }
            }
        }
    }

    private fun set(state: FirstRunState) {
        bibleImport.state.value = state
        composeRule.waitForIdle()
    }

    private fun step(label: String) = composeRule.onNodeWithText(label)

    // Only the current step has a selection state.
    private fun SemanticsNodeInteraction.assertIsNotCurrent() {
        assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
    }

    private fun assertText(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    private fun assertErrorBanner() {
        assertText("No se pudo preparar tu Biblia")
        assertText("No quedó nada a medias.")
        assertText("Reintentar")
    }

    private fun assertBar(fraction: Float) {
        composeRule
            .onNodeWithContentDescription(BAR)
            .assertRangeInfoEquals(ProgressBarRangeInfo(fraction, 0f..1f))
    }

    private fun assertAnnounced(text: String) {
        composeRule.onNodeWithContentDescription(text).assertContentDescriptionEquals(text)
    }

    private companion object {
        const val BAR = "Progreso de la preparación"

        fun running(progress: ImportProgress) = FirstRunState.Running(progress)
    }
}
