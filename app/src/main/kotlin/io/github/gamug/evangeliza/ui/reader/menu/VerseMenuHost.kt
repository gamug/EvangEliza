package io.github.gamug.evangeliza.ui.reader.menu

import android.content.res.Resources
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.ui.reader.ChapterTextState
import io.github.gamug.evangeliza.ui.reader.MarkActions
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
 * Copiar says so in [notices] before Android 13. Guardar, the colors and Añadir nota go through
 * the marks of the reader, and their removal dialog and note editor show here too. Back closes
 * the menu.
 */
@Composable
internal fun VerseMenuHost(
    loaded: ReaderUiState.Loaded,
    menu: VerseMenuState,
    textState: ChapterTextState,
    notices: SnackbarHostState,
    actions: ReaderActions
) {
    val marks = actions.text.marks
    val writing = remember { mutableStateOf(false) }
    val editorNotices = remember { SnackbarHostState() }
    val context = MenuContext(
        loaded,
        menu,
        textState,
        marks,
        writing,
        NoticeHosts(notices, editorNotices)
    )
    val target = menu.target
    val applied = remember(loaded.marks, target) {
        target?.let { appliedMarks(loaded.marks, it) } ?: AppliedMarks.NONE
    }
    BackHandler(enabled = menu.isOpen, onBack = context::dismiss)
    LaunchedEffect(menu.openedAt) { if (applied.color != null) menu.stripOpen = true }
    if (marks != null) {
        OutcomeNotices(context, marks)
        ListRequests(loaded, context, marks)
    }
    VerseMenuPopup(
        loaded.chapter,
        menu,
        applied,
        notices,
        rowActions(context, loaded.chapter, applied, actions)
    )
    MarkOverlays(context)
}

@Composable
private fun rowActions(
    context: MenuContext,
    chapter: Chapter,
    applied: AppliedMarks,
    actions: ReaderActions
): VerseMenuActions {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copiedOne = stringResource(R.string.reader_copied_one)
    val copiedMany = stringResource(R.string.reader_copied_many)
    val noteFailed = stringResource(R.string.note_open_failed)
    val share by rememberUpdatedState(actions.text.onShareText)
    val resources = LocalResources.current
    val detail by rememberUpdatedState(actions.text.onDetail)
    val shown by rememberUpdatedState(actions.progress.onMenuShown)
    val current by rememberUpdatedState(applied)
    val latest by rememberUpdatedState(context)
    val detailWired = actions.text.onDetail != null
    return remember(chapter, clipboard, scope, copiedOne, copiedMany, noteFailed, detailWired) {
        VerseMenuActions(
            onRow = { id ->
                val menu = latest.menu
                val target = menu.target
                if (target != null) {
                    when (id) {
                        MenuRowId.COPY -> {
                            val notice = if (target.first == target.last) copiedOne else copiedMany
                            val text = menuText(chapter, target)
                            scope.launch { copy(clipboard, latest.hosts.menu, text, notice) }
                            latest.dismiss()
                        }

                        MenuRowId.SHARE -> {
                            share(menuText(chapter, target))
                            latest.dismiss()
                        }

                        MenuRowId.BOOKMARK -> latest.bookmark(current)

                        MenuRowId.HIGHLIGHT -> menu.stripOpen = !menu.stripOpen

                        MenuRowId.NOTE -> scope.launch {
                            if (!latest.note(current)) latest.hosts.menu.showSnackbar(noteFailed)
                        }

                        MenuRowId.ASK, MenuRowId.RELATED -> {
                            val field = if (id == MenuRowId.ASK) {
                                target.askField(chapter)
                            } else {
                                relatedField(resources, target.reference(chapter))
                            }
                            detail?.invoke(field)
                            latest.dismiss()
                        }

                        else -> Unit
                    }
                }
            },
            onDismiss = { latest.dismiss() },
            onShown = { shown(it) },
            onColor = { latest.highlight(it, current) },
            detailWired = detailWired
        )
    }
}

// What Buscar pasajes relacionados puts in the field of Charlar: "Pasajes relacionados con Juan 3:16".
internal fun relatedField(resources: Resources, reference: String): String =
    resources.getString(R.string.charlar_related_field, reference)

// Copiar: the text goes to the clipboard; before Android 13 the reader is told.
private suspend fun copy(
    clipboard: Clipboard,
    notices: SnackbarHostState,
    text: String,
    notice: String
) {
    clipboard.copyPassage(text)
    if (showsCopiedNotice(Build.VERSION.SDK_INT)) {
        notices.currentSnackbarData?.dismiss()
        notices.showSnackbar(notice)
    }
}

// Takes the outcome of every write into the menu and shows its notice. A notice runs in the scope
// of the host, so that a new composition does not cut it short.
@Composable
private fun OutcomeNotices(context: MenuContext, marks: MarkActions) {
    val texts = rememberNoticeTexts()
    val android = LocalContext.current
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(context)
    val retry by rememberUpdatedState(marks.onRetry)
    LaunchedEffect(marks.outcomes, texts) {
        marks.outcomes.collect { outcome ->
            val notice = latest.onOutcome(outcome)
            val host = latest.noticeHost()
            scope.launch { host.showNotice(notice, texts, android.talkBackOn()) { retry() } }
        }
    }
}

// What a tap in the list of bookmarks and notes asked of this chapter, once it is on screen: a
// note opens in its editor and a bookmarked verse flashes. Each is consumed before it runs.
@Composable
private fun ListRequests(loaded: ReaderUiState.Loaded, context: MenuContext, marks: MarkActions) {
    val resolver = LocalContext.current.contentResolver
    val noteFailed = stringResource(R.string.note_open_failed)
    val latest by rememberUpdatedState(context)
    val ref = ChapterRef(loaded.chapter.book.number, loaded.chapter.number)
    LaunchedEffect(marks.listRequests, ref, loaded.pending) {
        if (loaded.pending) return@LaunchedEffect
        marks.listRequests.collect { request ->
            if (request != null && request.ref == ref) {
                marks.onListRequestHandled()
                when (request) {
                    is ListRequest.OpenNote -> {
                        val note = marks.loadNote(request.noteId)
                        if (note == null) {
                            latest.hosts.menu.showSnackbar(noteFailed)
                        } else {
                            latest.menu.startEditor(editorOf(loaded.chapter, note))
                        }
                    }

                    is ListRequest.Flash -> {
                        val animated = Settings.Global.getFloat(
                            resolver,
                            Settings.Global.ANIMATOR_DURATION_SCALE,
                            1f
                        ) != 0f
                        latest.menu.flash.run(request.verse, animated)
                    }
                }
            }
        }
    }
}

// The removal dialog (S-10) and the note editor (S-09) over the reader.
@Composable
private fun MarkOverlays(context: MenuContext) {
    val menu = context.menu
    menu.removal?.let { removal ->
        RemoveMarkDialog(
            removal = removal,
            onConfirm = context::confirmRemoval,
            onCancel = { menu.removal = null }
        )
    }
    menu.editor?.let { editor ->
        NoteEditorSheet(
            target = editor,
            saving = context.writing.value,
            actions = NoteEditorActions(
                onSave = { context.saveNote(editor, it) },
                onRemove = {
                    editor.noteId?.let { menu.removal = Removal.Note(it, editor.reference) }
                },
                onClosed = { menu.editor = null }
            ),
            notices = context.hosts.editor
        )
    }
}

// The two lines Copiar versículo and Compartir use for [target].
private fun menuText(chapter: Chapter, target: MenuTarget): String = when (target) {
    is MenuTarget.Verses -> versesText(chapter, target.numbers)
    is MenuTarget.Words -> passageText(chapter, target.picked)
}
