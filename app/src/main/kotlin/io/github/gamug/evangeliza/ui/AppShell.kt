package io.github.gamug.evangeliza.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.gamug.evangeliza.ui.navigation.AppNavHost
import io.github.gamug.evangeliza.ui.navigation.EvangelizaTabBar
import io.github.gamug.evangeliza.ui.navigation.LeerScreens
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.Routes
import io.github.gamug.evangeliza.ui.navigation.ShellLinks
import io.github.gamug.evangeliza.ui.navigation.ShellScreens
import io.github.gamug.evangeliza.ui.navigation.TabPlaceholder
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.navigation.navigateToTab
import io.github.gamug.evangeliza.ui.navigation.topLevelTab
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.launch

@Composable
fun AppShell(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    tabContent: @Composable (TopLevelTab) -> Unit = { TabPlaceholder(tab = it) },
    leerScreens: LeerScreens? = null,
    otherScreens: OtherTabScreens = OtherTabScreens()
) {
    val entry by navController.currentBackStackEntryAsState()
    val selected = entry?.destination.topLevelTab()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val links = rememberSaveable(saver = ShellLinks.Saver) { ShellLinks() }
    val shell = remember(leerScreens, otherScreens, drawerState, scope, links) {
        ShellScreens(
            leer = leerScreens,
            ajustes = otherScreens.ajustes,
            openLeerDrawer = { scope.launch { drawerState.open() } },
            charlar = otherScreens.charlar,
            links = links
        )
    }
    // The drawer belongs to the Leer tab: another tab closes it at once.
    LaunchedEffect(selected) {
        if (selected != TopLevelTab.Leer) drawerState.snapTo(DrawerValue.Closed)
    }
    val content: @Composable () -> Unit = {
        ShellScaffold(modifier, navController, tabContent, shell, entry)
    }
    if (leerScreens == null) {
        content()
    } else {
        val owner = if (selected == TopLevelTab.Leer) leerGraphEntry(navController, entry) else null
        ModalNavigationDrawer(
            drawerContent = {
                DrawerSheet(drawerState) { open ->
                    if (owner != null) {
                        leerScreens.Drawer(
                            owner = owner,
                            open = open,
                            onClose = { scope.launch { drawerState.close() } }
                        )
                    }
                }
            },
            drawerState = drawerState,
            // Closed, the edge drag must not take the chapter swipe of the reader.
            gesturesEnabled = drawerState.isOpen,
            content = content
        )
        // It must stay after AppNavHost: the callback registered last handles back first.
        BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }
    }
}

// The entry of the Leer graph, which owns what the reader and the drawer share.
private fun leerGraphEntry(navController: NavHostController, current: NavBackStackEntry?) =
    if (current ==
        null
    ) {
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

@Composable
private fun ShellScaffold(
    modifier: Modifier,
    navController: NavHostController,
    tabContent: @Composable (TopLevelTab) -> Unit,
    shell: ShellScreens,
    entry: NavBackStackEntry?
) {
    val selected = entry?.destination.topLevelTab()
    // Read here: only this scope observes the entry, and the content below needs it to follow.
    val startIsBelow = entry != null &&
        navController.previousBackStackEntry?.destination.topLevelTab() == TopLevelTab.Start
    Scaffold(
        modifier = modifier,
        bottomBar = {
            // The picker is full screen (docs/design/picker.html).
            if (entry?.destination?.route != Routes.LEER_PICKER) {
                EvangelizaTabBar(
                    selected,
                    onSelect = { tab ->
                        // A tap on the bar is the user's own way: back no longer returns to a sender.
                        shell.links.origin = null
                        navController.navigateToTab(tab)
                    }
                )
            }
        }
    ) { padding ->
        AppNavHost(
            navController = navController,
            tabContent = tabContent,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            screens = shell
        )
        // Back from another tab goes to the start tab and keeps the state of the tab left.
        // It must stay after AppNavHost: the callback registered last handles back first.
        BackHandler(enabled = selected != TopLevelTab.Start && startIsBelow) {
            navController.navigateToTab(TopLevelTab.Start)
        }
    }
}
