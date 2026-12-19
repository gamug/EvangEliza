package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.runtime.Composable
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A passage the Leer tab should open; [flash] is true when the verse should fade in the selection color. */
data class PassageLink(val target: PassageTarget, val flash: Boolean)

/** A new chat that opens in [mode] with [text] in the compose field, without running it. */
data class CharlarArrival(val mode: EffortMode, val text: String)

private val NoArrivals: StateFlow<CharlarArrival?> = MutableStateFlow(null)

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
    val onArrivalHandled: () -> Unit = {}
)

/** The Charlar screen of the shell. */
interface CharlarScreens {
    @Composable
    fun Chat(navigation: CharlarNavigation)
}

/** The real screens of the tabs other than Leer; a null one is stood in for by the tab placeholder. */
class OtherTabScreens(val charlar: CharlarScreens? = null, val ajustes: AjustesScreens? = null)
