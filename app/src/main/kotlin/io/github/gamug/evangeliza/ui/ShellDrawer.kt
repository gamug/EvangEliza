package io.github.gamug.evangeliza.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import io.github.gamug.evangeliza.ui.navigation.CharlarScreens
import io.github.gamug.evangeliza.ui.navigation.LeerScreens
import io.github.gamug.evangeliza.ui.navigation.Routes
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.navigation.topLevelTab
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The real screens that have a drawer; a null one has none. */
internal class DrawerScreens(val leer: LeerScreens?, val charlar: CharlarScreens?)

/** The one drawer of the shell: [tab] is the tab it was opened for, and its content follows that tab. */
@Stable
internal class ShellDrawerState(
    val state: DrawerState,
    private val scope: CoroutineScope,
    private val chosen: MutableState<TopLevelTab?>
) {
    val tab: TopLevelTab? get() = chosen.value

    fun open(tab: TopLevelTab) {
        chosen.value = tab
        scope.launch { state.open() }
    }

    fun close() {
        scope.launch { state.close() }
    }

    /** True while the drawer is open or opening. */
    fun isOpen(): Boolean = state.targetValue == DrawerValue.Open

    /** True from the start of the opening to the end of the closing, when the sheet can still hold the focus. */
    fun isShowing(): Boolean = isOpen() || !state.isClosed
}

@Composable
internal fun rememberShellDrawerState(): ShellDrawerState {
    val state = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val chosen = rememberSaveable { mutableStateOf<TopLevelTab?>(null) }
    return remember(state, scope, chosen) { ShellDrawerState(state, scope, chosen) }
}

/**
 * The drawer of the shell around [content]. Its own content depends on the tab: Leer shows history and marks,
 * Charlar the saved chats. Another tab closes it at once.
 */
@Composable
internal fun ShellDrawer(
    drawer: ShellDrawerState,
    navController: NavHostController,
    entry: NavBackStackEntry?,
    screens: DrawerScreens,
    content: @Composable () -> Unit
) {
    val selected = entry?.destination.topLevelTab()
    LaunchedEffect(selected) {
        if (selected == null || selected != drawer.tab) drawer.state.snapTo(DrawerValue.Closed)
    }
    ModalNavigationDrawer(
        drawerContent = {
            DrawerSheet(drawer.state) { open ->
                DrawerContent(drawer, navController, entry, open, screens)
            }
        },
        drawerState = drawer.state,
        // Closed, the edge drag must not take the chapter swipe of the reader.
        gesturesEnabled = drawer.state.isOpen,
        content = content
    )
    // Composed only while the drawer is open, so it is registered after the callbacks of the navigation (the host
    // pops a tab, the shell goes to the start tab) and handles back first.
    if (drawer.isOpen() || drawer.state.isOpen) BackHandler { drawer.close() }
}

/** The content for the tab the drawer was opened for, only while that tab is the one on screen. */
@Composable
private fun DrawerContent(
    drawer: ShellDrawerState,
    navController: NavHostController,
    entry: NavBackStackEntry?,
    open: Boolean,
    screens: DrawerScreens
) {
    val selected = entry?.destination.topLevelTab()
    if (entry == null || selected == null || selected != drawer.tab) return
    // Leer shares its state through the graph; the chat and its drawer share the entry of Charlar.
    when (selected) {
        TopLevelTab.Leer -> leerGraphEntry(navController, entry)?.let {
            screens.leer?.Drawer(it, open, drawer::close)
        }

        TopLevelTab.Charlar -> screens.charlar?.Drawer(entry, open, drawer::close)

        else -> Unit
    }
}

// The entry of the Leer graph, which owns what the reader and the drawer share.
private fun leerGraphEntry(navController: NavHostController, current: NavBackStackEntry?) =
    if (current == null) {
        null
    } else {
        runCatching { navController.getBackStackEntry(Routes.LEER) }.getOrNull()
    }

/** The sheet of the drawer; [content] is told whether the drawer is open or opening. */
@Composable
private fun DrawerSheet(state: DrawerState, content: @Composable (open: Boolean) -> Unit) {
    val colors = EvangelizaTheme.colors
    val open = state.targetValue == DrawerValue.Open
    ModalDrawerSheet(
        drawerContainerColor = colors.surface,
        drawerContentColor = colors.ink
    ) {
        // Nothing is composed while the drawer is closed, so it costs nothing and is not read aloud.
        if (open || !state.isClosed) content(open)
    }
}
