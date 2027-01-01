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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.search.EffortMode

// --motion-medium and the standard easing of docs/DESIGN.md.
private const val FADE_MILLIS = 200
private val StandardEasing = CubicBezierEasing(a = 0.25f, b = 0.1f, c = 0.25f, d = 1f)

@Composable
fun AppNavHost(
    navController: NavHostController,
    tabContent: @Composable (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
    screens: ShellScreens = ShellScreens()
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
            when (tab) {
                TopLevelTab.Leer -> leerGraph(navController, tabContent, screens)

                TopLevelTab.Ajustes -> ajustesGraph(navController, tabContent, screens.ajustes)

                TopLevelTab.Charlar -> composable(route = tab.route) {
                    val chat = screens.charlar
                    if (chat == null) {
                        tabContent(tab)
                    } else {
                        val links = screens.links
                        val drawer = screens.charlarDrawer
                        chat.Chat(
                            remember(navController, links, drawer) {
                                charlarNavigation(navController, links, drawer)
                            }
                        )
                    }
                }

                else -> composable(route = tab.route) { tabContent(tab) }
            }
        }
    }
}

// Leer is a graph, so that its screens can share the reader's state.
private fun NavGraphBuilder.leerGraph(
    navController: NavHostController,
    tabContent: @Composable (TopLevelTab) -> Unit,
    shell: ShellScreens
) {
    val screens = shell.leer
    val actions = LeerActions(
        openPicker = {
            navController.navigate(Routes.LEER_PICKER) { launchSingleTop = true }
        },
        closePicker = { navController.popIfCurrent(Routes.LEER_PICKER) },
        openReadingSettings = {
            navController.navigate(Routes.LEER_READING) { launchSingleTop = true }
        },
        openHistory = shell.openLeerDrawer,
        links = leerLinks(navController, shell.links)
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
        composable(route = Routes.LEER_READING) {
            shell.ajustes?.Reading(
                onBack = { navController.popIfCurrent(Routes.LEER_READING) },
                backLabel = R.string.reading_back_reader
            )
        }
    }
}

// Ajustes is a graph, so that its sub-screens come back to the root list.
private fun NavGraphBuilder.ajustesGraph(
    navController: NavHostController,
    tabContent: @Composable (TopLevelTab) -> Unit,
    screens: AjustesScreens?
) {
    navigation(route = Routes.AJUSTES, startDestination = Routes.AJUSTES_ROOT) {
        composable(route = Routes.AJUSTES_ROOT) {
            if (screens == null) {
                tabContent(TopLevelTab.Ajustes)
            } else {
                screens.Root(
                    onOpenVersions = {
                        navController.navigate(Routes.AJUSTES_VERSIONS) { launchSingleTop = true }
                    },
                    onOpenReading = {
                        navController.navigate(Routes.AJUSTES_READING) { launchSingleTop = true }
                    },
                    onOpenAi = {
                        navController.navigate(Routes.ajustesAi()) { launchSingleTop = true }
                    },
                    onOpenPrivacy = {
                        navController.navigate(Routes.AJUSTES_PRIVACY) { launchSingleTop = true }
                    }
                )
            }
        }
        composable(route = Routes.AJUSTES_VERSIONS) {
            screens?.Versions(onBack = { navController.popIfCurrent(Routes.AJUSTES_VERSIONS) })
        }
        composable(route = Routes.AJUSTES_PRIVACY) {
            screens?.Privacy(onBack = { navController.popIfCurrent(Routes.AJUSTES_PRIVACY) })
        }
        composable(route = Routes.AJUSTES_READING) {
            screens?.Reading(
                onBack = { navController.popIfCurrent(Routes.AJUSTES_READING) },
                backLabel = R.string.settings_back
            )
        }
        composable(
            route = Routes.AJUSTES_AI_PATTERN,
            arguments = listOf(
                navArgument(Routes.AJUSTES_AI_REJECTED_ARG) {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument(Routes.AJUSTES_AI_CHARLAR_ARG) {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { entry ->
            // Back returns to the chat when it was opened from there, and to the list otherwise.
            val rejected = entry.arguments?.getBoolean(Routes.AJUSTES_AI_REJECTED_ARG) == true
            val fromCharlar = entry.arguments?.getBoolean(Routes.AJUSTES_AI_CHARLAR_ARG) == true
            screens?.Ai(
                onBack = { navController.popIfCurrent(Routes.AJUSTES_AI_PATTERN) },
                backLabel = if (fromCharlar) R.string.ai_back_charlar else R.string.settings_back,
                keyRejected = rejected
            )
        }
    }
}

// A passage asked of Charlar opens in Leer, and back from there returns to Charlar.
private fun charlarNavigation(
    navController: NavHostController,
    links: ShellLinks,
    drawer: CharlarDrawer
) = CharlarNavigation(
    openPassage = { link ->
        links.openPassage(link)
        links.origin = TopLevelTab.Charlar
        navController.navigateToTab(TopLevelTab.Leer)
    },
    arrivals = links.arrival,
    onArrivalHandled = links::consumeArrival,
    openAiSettings = { keyRejected ->
        navController.navigate(Routes.ajustesAi(keyRejected, fromCharlar = true)) {
            launchSingleTop = true
        }
    },
    drawer = drawer
)

private fun leerLinks(navController: NavHostController, links: ShellLinks) = LeerLinks(
    passages = links.passage,
    onPassageHandled = links::consumePassage,
    hasOrigin = { links.origin != null },
    backToOrigin = {
        val origin = links.origin
        links.origin = null
        if (origin != null) navController.navigateToTab(origin)
    },
    searchInCharlar = { text ->
        links.arrive(CharlarArrival(EffortMode.BUSCAR, text))
        links.origin = null
        navController.navigateToTab(TopLevelTab.Charlar)
    },
    detailInCharlar = { text ->
        links.arrive(CharlarArrival(EffortMode.BUSCAR_EN_DETALLE, text))
        links.origin = null
        navController.navigateToTab(TopLevelTab.Charlar)
    }
)

// A second tap during the fade must not pop the screen below too.
private fun NavHostController.popIfCurrent(route: String) {
    if (currentDestination?.route == route) popBackStack()
}
