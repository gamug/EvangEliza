package io.github.gamug.evangeliza.ui.reader.menu

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.ui.reader.ChapterTextState
import io.github.gamug.evangeliza.ui.reader.ReaderActions
import io.github.gamug.evangeliza.ui.reader.ReaderUiState
import io.github.gamug.evangeliza.ui.reader.copyPassage
import io.github.gamug.evangeliza.ui.reader.passageText
import io.github.gamug.evangeliza.ui.reader.showsCopiedNotice
import io.github.gamug.evangeliza.ui.reader.versesText
import kotlinx.coroutines.launch

/**
 * Shows the verse menu of [loaded] while [menu] has a target, and runs its rows. Copiar versículo
 * and Compartir take the text of the target and then close the menu and clear the selection;
 * Copiar says so in [notices] before Android 13. Back closes the menu.
 */
@Composable
internal fun VerseMenuHost(
    loaded: ReaderUiState.Loaded,
    menu: VerseMenuState,
    textState: ChapterTextState,
    notices: SnackbarHostState,
    actions: ReaderActions
) {
    val chapter = loaded.chapter
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copiedOne = stringResource(R.string.reader_copied_one)
    val copiedMany = stringResource(R.string.reader_copied_many)
    val share by rememberUpdatedState(actions.text.onShareText)
    val shown by rememberUpdatedState(actions.progress.onMenuShown)
    val dismiss = {
        if (menu.target is MenuTarget.Words) textState.selection = null
        menu.close()
    }
    BackHandler(enabled = menu.isOpen, onBack = dismiss)
    val menuActions =
        remember(chapter, menu, textState, clipboard, scope, notices, copiedOne, copiedMany) {
            VerseMenuActions(
                onRow = { id ->
                    val target = menu.target
                    if (target != null && id == MenuRowId.COPY) {
                        val text = menuText(chapter, target)
                        val notice = if (target.first == target.last) copiedOne else copiedMany
                        scope.launch {
                            clipboard.copyPassage(text)
                            if (showsCopiedNotice(Build.VERSION.SDK_INT)) {
                                notices.currentSnackbarData?.dismiss()
                                notices.showSnackbar(notice)
                            }
                        }
                        dismiss()
                    } else if (target != null && id == MenuRowId.SHARE) {
                        share(menuText(chapter, target))
                        dismiss()
                    }
                },
                onDismiss = dismiss,
                onShown = { shown(it) }
            )
        }
    VerseMenuPopup(chapter, menu, AppliedMarks.NONE, menuActions)
}

// The two lines Copiar versículo and Compartir use for [target].
private fun menuText(chapter: Chapter, target: MenuTarget): String = when (target) {
    is MenuTarget.Verses -> versesText(chapter, target.numbers)
    is MenuTarget.Words -> passageText(chapter, target.picked)
}
