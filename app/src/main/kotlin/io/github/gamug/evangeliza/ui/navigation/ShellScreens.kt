package io.github.gamug.evangeliza.ui.navigation

/** The real screens of the shell; a null group is stood in for by the tab placeholder. */
class ShellScreens(
    val leer: LeerScreens? = null,
    val ajustes: AjustesScreens? = null,
    /** Opens the drawer of the Leer tab. */
    val openLeerDrawer: () -> Unit = {},
    val charlar: CharlarScreens? = null,
    /** What the Charlar screen can ask of the shell. */
    val charlarNavigation: CharlarNavigation = CharlarNavigation()
)
