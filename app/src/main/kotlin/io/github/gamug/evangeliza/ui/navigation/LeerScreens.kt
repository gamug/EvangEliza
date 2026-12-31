package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelStoreOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private val NoPassages: StateFlow<PassageLink?> = MutableStateFlow(null)

/** What the Leer screens share with the other tabs. The defaults stand for a shell that links nothing. */
class LeerLinks(
    /** The passage another tab asks the reader to open; null while none is waiting. */
    val passages: StateFlow<PassageLink?> = NoPassages,
    /** Tells the shell that the passage in [passages] was taken. */
    val onPassageHandled: () -> Unit = {},
    /** True while back should return to the tab that sent the passage. */
    val hasOrigin: () -> Boolean = { false },
    /** Returns to the tab that sent the passage. */
    val backToOrigin: () -> Unit = {},
    /** Searches the selected text in Charlar; null hides the button that leads there. */
    val searchInCharlar: ((String) -> Unit)? = null,
    /** Opens Charlar in Buscar en detalle with the text in the field; null disables the two verse menu rows. */
    val detailInCharlar: ((String) -> Unit)? = null
)

/** What the Leer screens can ask of the navigation. */
class LeerActions(
    val openPicker: () -> Unit,
    val closePicker: () -> Unit,
    val openReadingSettings: () -> Unit,
    val openHistory: () -> Unit,
    val links: LeerLinks = LeerLinks()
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
