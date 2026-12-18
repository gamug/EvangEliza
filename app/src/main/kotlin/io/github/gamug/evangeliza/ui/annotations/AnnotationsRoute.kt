package io.github.gamug.evangeliza.ui.annotations

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.domain.annotations.AnnotationListItem
import io.github.gamug.evangeliza.domain.annotations.GetAnnotationList
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.ui.drawer.DrawerLinks
import io.github.gamug.evangeliza.ui.reader.menu.ListRequest

/**
 * The bookmarks and notes panel over the reader's view models. The list is read again each time
 * the panel shows with the drawer [open]. A tapped row closes the drawer and asks the reader for
 * its passage; a note also asks for its editor, and a bookmark for a flash of its verse.
 */
@Composable
internal fun AnnotationsRoute(
    links: DrawerLinks,
    container: AppContainer,
    owner: ViewModelStoreOwner,
    open: Boolean
) {
    val viewModel = viewModel(owner) {
        val repository = container.readingRepository
        AnnotationsViewModel(
            resolveVersion = ResolveReadingVersion(repository, container.activeVersion),
            getList = GetAnnotationList(container.annotations.list, repository)
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current by rememberUpdatedState(links)
    LaunchedEffect(open) { if (open) viewModel.refresh() }
    AnnotationsPanel(
        state = state,
        actions = AnnotationsActions(
            onSelect = { item -> current.open(item) },
            onRetry = viewModel::refresh
        )
    )
}

// Closes the drawer and opens the passage of [item]. A passage the version lacks goes through the
// picker, as in the history, and asks for nothing more.
private fun DrawerLinks.open(item: AnnotationListItem) {
    val entry = item.entry
    val first = entry.verses.first
    onClose()
    reader.request(first.book, first.chapter, first.verse)
    if (!item.available) return
    val ref = entry.verses.ref
    val noteId = entry.noteId
    marks.requestFromList(
        if (noteId !=
            null
        ) {
            ListRequest.OpenNote(noteId, ref)
        } else {
            ListRequest.Flash(ref, first.verse)
        }
    )
}
