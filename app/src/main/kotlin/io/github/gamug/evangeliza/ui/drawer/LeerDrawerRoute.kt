package io.github.gamug.evangeliza.ui.drawer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.ui.annotations.AnnotationsRoute
import io.github.gamug.evangeliza.ui.history.HistoryRoute
import io.github.gamug.evangeliza.ui.reader.ReaderViewModel
import io.github.gamug.evangeliza.ui.reader.menu.ChapterMarksViewModel

/** What the panels of the drawer ask of the reader, and how they close the drawer. */
class DrawerLinks(
    val reader: ReaderViewModel,
    val marks: ChapterMarksViewModel,
    val onClose: () -> Unit
)

/**
 * The tab the drawer opens on. It lives with the Leer graph, so the last tab used is kept while
 * the app is alive; the first time it is Historial.
 */
internal class DrawerTabState : ViewModel() {
    var tab by mutableStateOf(DrawerTab.HISTORY)
}

/** The Leer drawer over [links]; [open] is true while it is open or opening. */
@Composable
internal fun LeerDrawerRoute(
    links: DrawerLinks,
    container: AppContainer,
    owner: ViewModelStoreOwner,
    open: Boolean
) {
    val tabState = viewModel(owner) { DrawerTabState() }
    LeerDrawer(
        tab = tabState.tab,
        onTab = { tabState.tab = it },
        onClose = links.onClose
    ) {
        when (tabState.tab) {
            DrawerTab.HISTORY ->
                HistoryRoute(links.reader, container, owner, open, links.onClose)

            DrawerTab.MARKS -> AnnotationsRoute(links, container, owner, open)
        }
    }
}
