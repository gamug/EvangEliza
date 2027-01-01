package io.github.gamug.evangeliza.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.gamug.evangeliza.ui.navigation.AppNavHost
import io.github.gamug.evangeliza.ui.navigation.CharlarDrawer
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

@Composable
fun AppShell(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    tabContent: @Composable (TopLevelTab) -> Unit = { TabPlaceholder(tab = it) },
    leerScreens: LeerScreens? = null,
    otherScreens: OtherTabScreens = OtherTabScreens()
) {
    val entry by navController.currentBackStackEntryAsState()
    val drawer = rememberShellDrawerState()
    val links = rememberSaveable(saver = ShellLinks.Saver) { ShellLinks() }
    val hasChatDrawer = otherScreens.charlar != null
    val shell = remember(leerScreens, otherScreens, drawer, links) {
        ShellScreens(
            leer = leerScreens,
            ajustes = otherScreens.ajustes,
            openLeerDrawer = { drawer.open(TopLevelTab.Leer) },
            charlar = otherScreens.charlar,
            links = links,
            charlarDrawer = CharlarDrawer(
                open = if (hasChatDrawer) ({ drawer.open(TopLevelTab.Charlar) }) else null,
                close = drawer::close,
                isOpen = drawer::isOpen,
                isShowing = drawer::isShowing
            )
        )
    }
    val content: @Composable () -> Unit = {
        ShellScaffold(modifier, navController, tabContent, shell, entry)
    }
    if (leerScreens == null && otherScreens.charlar == null) {
        content()
    } else {
        ShellDrawer(
            drawer,
            navController,
            entry,
            DrawerScreens(leerScreens, otherScreens.charlar),
            content
        )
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
