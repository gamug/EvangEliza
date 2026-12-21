package io.github.gamug.evangeliza.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.domain.bible.BibleImport
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice
import io.github.gamug.evangeliza.ui.firstrun.FirstRunScreen
import io.github.gamug.evangeliza.ui.firstrun.FirstRunUiState
import io.github.gamug.evangeliza.ui.firstrun.FirstRunViewModel
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.delay

internal const val DONE_PAUSE_MILLIS = 800L

/**
 * Shows S-01 until the bundled Bibles are stored, then the app. [shell] is told whether it comes
 * right after the first import. [onShellShown] runs once the shell is on screen (it starts the search engine).
 */
@Composable
fun AppRoot(
    bibleImport: BibleImport,
    tabsCard: TabsCardNotice,
    modifier: Modifier = Modifier,
    onShellShown: () -> Unit = {},
    shell: @Composable (fromFirstRun: Boolean) -> Unit = { AppShell() }
) {
    val viewModel = viewModel {
        FirstRunViewModel(bibleImport, tabsCard)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Saved so that a recreated activity does not show the end of the import again.
    var donePauseOver by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxSize()) {
        when (val current = state) {
            FirstRunUiState.Checking -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EvangelizaTheme.colors.bg)
            )

            FirstRunUiState.NotNeeded -> {
                LaunchedEffect(Unit) { onShellShown() }
                shell(false)
            }

            // One call site for every state, so the screen and its live region stay when the import ends.
            is FirstRunUiState.Screen -> if (current == FirstRunUiState.Done && donePauseOver) {
                LaunchedEffect(Unit) { onShellShown() }
                shell(true)
            } else {
                if (current == FirstRunUiState.Done) {
                    LaunchedEffect(Unit) {
                        delay(DONE_PAUSE_MILLIS)
                        donePauseOver = true
                    }
                }
                FirstRunScreen(state = current, onRetry = viewModel::retry)
            }
        }
    }
}
