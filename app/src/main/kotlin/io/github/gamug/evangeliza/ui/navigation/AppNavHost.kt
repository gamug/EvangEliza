package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
                // Leer is a graph, so that its screens can share the reader's state.
                navigation(route = tab.route, startDestination = Routes.LEER_READER) {
                    composable(route = Routes.LEER_READER) { entry ->
                        if (leerScreens == null) {
                            tabContent(tab)
                        } else {
                            val graph = remember(entry) {
                                navController.getBackStackEntry(Routes.LEER)
                            }
                            // There is no picker yet.
                            leerScreens.Reader(graph, LeerActions(openPicker = {}))
                        }
                    }
                }
            } else {
                composable(route = tab.route) { tabContent(tab) }
            }
        }
    }
}
