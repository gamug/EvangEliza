package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A passage the Leer tab should open; [flash] is true when the verse should fade in the selection color. */
data class PassageLink(val target: PassageTarget, val flash: Boolean)

/** A new chat that opens in [mode] with [text] in the compose field, without running it. */
data class CharlarArrival(val mode: EffortMode, val text: String)

private const val NO_ORIGIN = ""

/**
 * What the tabs ask of each other: a one-shot passage for the reader, a one-shot chat for Charlar,
 * and the tab that sent the reader a passage, so that back returns to it.
 */
class ShellLinks {
    private val requested = MutableStateFlow<PassageLink?>(null)
    private val arriving = MutableStateFlow<CharlarArrival?>(null)

    /** The passage the reader should open; null while none is waiting. */
    val passage: StateFlow<PassageLink?> = requested.asStateFlow()

    /** The chat that Charlar should start; null while none is waiting. */
    val arrival: StateFlow<CharlarArrival?> = arriving.asStateFlow()

    /** The tab that sent the reader a passage, or null when back should keep its usual way. */
    var origin: TopLevelTab? by mutableStateOf(null)

    fun openPassage(link: PassageLink) {
        requested.value = link
    }

    fun consumePassage() {
        requested.value = null
    }

    fun arrive(arrival: CharlarArrival) {
        arriving.value = arrival
    }

    fun consumeArrival() {
        arriving.value = null
    }

    companion object {
        /** Keeps only the origin tab across a process restart; one-shot requests are not worth keeping. */
        val Saver: Saver<ShellLinks, String> = Saver(
            save = { it.origin?.route ?: NO_ORIGIN },
            restore = { route -> ShellLinks().also { it.origin = TopLevelTab.fromRoute(route) } }
        )
    }
}
