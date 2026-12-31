package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelStoreOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private val NoArrivals: StateFlow<CharlarArrival?> = MutableStateFlow(null)

/**
 * The drawer of the Charlar tab, as the Charlar screen sees it. [open] is null when the shell has no drawer for it,
 * which hides the menu button; [close] closes it and [isOpen] is true while it is open or opening. [isShowing] is
 * true until the sheet is gone, so also while it closes.
 */
class CharlarDrawer(
    val open: (() -> Unit)? = null,
    val close: () -> Unit = {},
    val isOpen: () -> Boolean = { false },
    val isShowing: () -> Boolean = isOpen
)

/**
 * What the Charlar screen can ask of the shell. The defaults stand for a shell that does not link
 * the tabs: a passage opens nothing, the search settings button stays hidden and no chat arrives.
 */
class CharlarNavigation(
    /** Opens a passage in the Leer tab. */
    val openPassage: (PassageLink) -> Unit = {},
    /** Opens the search settings; null hides the button that leads to them. */
    val openSearchSettings: (() -> Unit)? = null,
    /** The chat that another tab asks for; null while none is waiting. */
    val arrivals: StateFlow<CharlarArrival?> = NoArrivals,
    /** Tells the shell that the arrival in [arrivals] was taken. */
    val onArrivalHandled: () -> Unit = {},
    /**
     * Opens the AI settings above the chat, without switching tabs, so back returns to the chat;
     * the argument is true when the provider rejected the key.
     */
    val openAiSettings: (keyRejected: Boolean) -> Unit = {},
    /** The drawer of the saved chats; its default has no button. */
    val drawer: CharlarDrawer = CharlarDrawer()
)

/** The Charlar screen of the shell. */
interface CharlarScreens {
    @Composable
    fun Chat(navigation: CharlarNavigation)

    /**
     * The content of the Charlar drawer; [open] is true while it is open or opening, [owner] holds the state of the
     * chat and [onClose] closes the drawer. Nothing by default.
     */
    @Composable
    fun Drawer(owner: ViewModelStoreOwner, open: Boolean, onClose: () -> Unit) = Unit
}

/** The real screens of the tabs other than Leer; a null one is stood in for by the tab placeholder. */
class OtherTabScreens(val charlar: CharlarScreens? = null, val ajustes: AjustesScreens? = null)
