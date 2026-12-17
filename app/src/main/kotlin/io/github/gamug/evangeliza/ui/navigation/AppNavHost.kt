package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navigation

// --motion-medium and the standard easing of docs/DESIGN.md.
private const val FADE_MILLIS = 200
private val StandardEasing = CubicBezierEasing(a = 0.25f, b = 0.1f, c = 0.25f, d = 1f)

@Composable
fun AppNavHost(
    navController: NavHostController,
    tabContent: @Composable (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
    leerScreens: LeerScreens? = null
) {
    val fade = tween<Float>(durationMillis = FADE_MILLIS, easing = StandardEasing)
    NavHost(
        navController = navController,
        startDestination = TopLevelTab.Start.route,
        modifier = modifier,
        enterTransition = { fadeIn(fade) },
        exitTransition = { fadeOut(fade) }
    ) {
        TopLevelTab.entries.forEach { tab ->
            if (tab == TopLevelTab.Leer) {
                leerGraph(navController, tabContent, leerScreens)
            } else {
                composable(route = tab.route) { tabContent(tab) }
            }
        }
    }
}

// Leer is a graph, so that its screens can share the reader's state.
private fun NavGraphBuilder.leerGraph(
    navController: NavHostController,
    tabContent: @Composable (TopLevelTab) -> Unit,
    screens: LeerScreens?
) {
    val actions = LeerActions(
        openPicker = {
            navController.navigate(Routes.LEER_PICKER) { launchSingleTop = true }
        },
        closePicker = {
            // A second tap during the fade must not pop the reader too.
            if (navController.currentDestination?.route == Routes.LEER_PICKER) {
                navController.popBackStack()
            }
        }
    )
    navigation(route = Routes.LEER, startDestination = Routes.LEER_READER) {
        composable(route = Routes.LEER_READER) { entry ->
            if (screens == null) {
                tabContent(TopLevelTab.Leer)
            } else {
                val graph = remember(entry) { navController.getBackStackEntry(Routes.LEER) }
                screens.Reader(graph, actions)
            }
        }
        composable(route = Routes.LEER_PICKER) { entry ->
            val graph = remember(entry) { navController.getBackStackEntry(Routes.LEER) }
            screens?.Picker(graph, actions)
        }
    }
}
