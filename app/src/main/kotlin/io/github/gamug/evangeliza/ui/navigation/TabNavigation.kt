package io.github.gamug.evangeliza.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination

/** Keeps only the start tab plus at most one other tab on the stack, saving each tab's state. */
fun NavController.navigateToTab(tab: TopLevelTab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
