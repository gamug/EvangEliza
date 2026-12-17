package io.github.gamug.evangeliza.ui.firstrun

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.BibleImport
import io.github.gamug.evangeliza.domain.bible.FirstRunState
import io.github.gamug.evangeliza.domain.bible.ImportProgress
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FirstRunViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val bibleImport = FakeImport()

    @Test
    fun startsTheImportOnce() {
        FirstRunViewModel(bibleImport)

        assertEquals(1, bibleImport.starts)
        assertEquals(0, bibleImport.retries)
    }

    @Test
    fun retryAsksTheImportToRetry() {
        FirstRunViewModel(bibleImport).retry()

        assertEquals(1, bibleImport.retries)
    }

    @Test
    fun hasTheCurrentStateBeforeAnythingRuns() {
        bibleImport.state.value = FirstRunState.NotNeeded

        val viewModel = FirstRunViewModel(bibleImport)

        assertEquals(FirstRunUiState.NotNeeded, viewModel.uiState.value)
    }

    @Test
    fun followsEveryStateOfTheImport() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = FirstRunViewModel(bibleImport)
        val cases = listOf(
            running(ImportProgress.Copying(35)) to FirstRunUiState.Copying(35),
            running(ImportProgress.Preparing(80)) to FirstRunUiState.Preparing(80),
            FirstRunState.Done to FirstRunUiState.Done,
            FirstRunState.NotNeeded to FirstRunUiState.NotNeeded,
            FirstRunState.Checking to FirstRunUiState.Checking
        )

        cases.forEach { (state, expected) ->
            bibleImport.state.value = state
            runCurrent()

            assertEquals(expected, viewModel.uiState.value)
        }
    }

    @Test
    fun namesAReasonOnlyForNoSpaceAndDamagedData() = runTest(mainDispatcher.testDispatcher) {
        val viewModel = FirstRunViewModel(bibleImport)

        ErrorCode.entries.forEach { code ->
            bibleImport.state.value = FirstRunState.Failed(code)
            runCurrent()

            val reason = when (code) {
                ErrorCode.STORAGE_FULL -> FirstRunFailure.NoSpace
                ErrorCode.DATA_DAMAGED -> FirstRunFailure.Damaged
                else -> null
            }
            assertEquals(code.name, FirstRunUiState.Failed(reason), viewModel.uiState.value)
        }
    }

    private fun running(progress: ImportProgress) = FirstRunState.Running(progress)

    private class FakeImport : BibleImport {
        override val state = MutableStateFlow<FirstRunState>(FirstRunState.Checking)
        var starts = 0
        var retries = 0

        override fun start() {
            starts++
        }

        override fun retry() {
            retries++
        }
    }
}
