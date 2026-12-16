package io.github.gamug.evangeliza.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import io.github.gamug.evangeliza.R

/** The bottom bar tabs, in the order of docs/DESIGN.md. */
enum class TopLevelTab(
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int
) {
    Leer(Routes.LEER, R.string.tab_leer, R.drawable.ic_tab_book),
    Buscar(Routes.BUSCAR, R.string.tab_buscar, R.drawable.ic_tab_search),
    Argumentar(Routes.ARGUMENTAR, R.string.tab_argumentar, R.drawable.ic_tab_chat),
    Ajustes(Routes.AJUSTES, R.string.tab_ajustes, R.drawable.ic_tab_settings);

    val tabTag: String get() = "tab_$route"
    val screenTag: String get() = "screen_$route"

    companion object {
        val Start = Leer

        fun fromRoute(route: String?): TopLevelTab? = entries.firstOrNull { it.route == route }
    }
}

/** The hierarchy is searched so that nested per-tab graphs still select their tab. */
internal fun NavDestination?.topLevelTab(): TopLevelTab? =
    this?.hierarchy?.firstNotNullOfOrNull { TopLevelTab.fromRoute(it.route) }
