package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelStoreOwner

/** What the Leer screens can ask of the navigation. */
class LeerActions(val openPicker: () -> Unit)

/** The screens of the Leer graph; [Reader]'s owner is the graph, shared by all of them. */
fun interface LeerScreens {
    @Composable
    fun Reader(owner: ViewModelStoreOwner, actions: LeerActions)
}
