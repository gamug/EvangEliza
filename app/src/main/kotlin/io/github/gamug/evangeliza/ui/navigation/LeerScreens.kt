package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelStoreOwner

/** What the Leer screens can ask of the navigation. */
class LeerActions(
    val openPicker: () -> Unit,
    val closePicker: () -> Unit,
    val openReadingSettings: () -> Unit,
    val openHistory: () -> Unit
)

/** The screens of the Leer graph; their owner is the graph, shared by all of them. */
interface LeerScreens {
    @Composable
    fun Reader(owner: ViewModelStoreOwner, actions: LeerActions)

    @Composable
    fun Picker(owner: ViewModelStoreOwner, actions: LeerActions)

    /** The content of the Leer drawer, with its tabs; [open] is true while it is open or opening. */
    @Composable
    fun Drawer(owner: ViewModelStoreOwner, open: Boolean, onClose: () -> Unit)
}
