package io.github.gamug.evangeliza.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable

/** The screens of the Ajustes graph. */
interface AjustesScreens {
    /** S-17, the root list. */
    @Composable
    fun Root(onOpenVersions: () -> Unit, onOpenReading: () -> Unit)

    /** S-18, the versions and their license notes. */
    @Composable
    fun Versions(onBack: () -> Unit)

    /** S-19; the back button is named [backLabel] because it can return to the reader. */
    @Composable
    fun Reading(onBack: () -> Unit, @StringRes backLabel: Int)
}
