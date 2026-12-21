package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.navigation.PassageLink

/** What the Charlar screen shows: the chat so far, the field and the mode of the next message. */
data class CharlarUiState(
    val mode: EffortMode = EffortMode.BUSCAR,
    val draft: String = "",
    val versionName: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val busy: Boolean = false,
    /** Counts the drafts that came from another tab; the field takes [draft] again each time it grows. */
    val arrivals: Int = 0,
    /** The download card of the version being read; see [visibleDownloadCard]. */
    val download: DownloadCard? = null
)

/** One entry of the chat log. */
sealed interface ChatMessage {
    val id: Int

    /** What the Reader typed, in the [mode] it was sent in. */
    data class Query(override val id: Int, val text: String, val mode: EffortMode) : ChatMessage

    /** The answer to the query [queryId], labelled with the version it was searched in. */
    data class Block(
        override val id: Int,
        val queryId: Int,
        val versionCode: String,
        val versionName: String,
        val body: BlockBody
    ) : ChatMessage
}

/** What a block of the chat holds. */
sealed interface BlockBody {
    /** Waiting for the answer; the [skeleton] cards show when it takes long. */
    data class Searching(val skeleton: Boolean) : BlockBody

    data class Cards(val items: List<BuscarItem>, val cutOff: Boolean, val limit: Int) : BlockBody

    data object NoResults : BlockBody

    data object TooManyWords : BlockBody

    data object Failed : BlockBody

    /** The [mode] needs the AI provider, which is not available yet. */
    data class Unavailable(val mode: EffortMode) : BlockBody
}

/** One-shot things the screen does once, apart from drawing the state. */
sealed interface CharlarEvent {
    data class OpenPassage(val link: PassageLink) : CharlarEvent

    data object FocusField : CharlarEvent

    data class ModeAnnounced(val mode: EffortMode) : CharlarEvent

    data class DownloadAnnounced(val announcement: DownloadAnnouncement) : CharlarEvent
}

/** The download card only shows in the AI modes: Buscar needs no download. */
internal fun CharlarUiState.visibleDownloadCard(): DownloadCard? = download?.takeIf {
    mode !=
        EffortMode.BUSCAR
}

internal fun CharlarUiState.withBody(blockId: Int, body: BlockBody): CharlarUiState = copy(
    messages = messages.map { message ->
        if (message is ChatMessage.Block && message.id == blockId) {
            message.copy(body = body)
        } else {
            message
        }
    }
)

internal fun CharlarUiState.withBlock(block: ChatMessage.Block): CharlarUiState =
    copy(messages = messages.map { if (it.id == block.id) block else it })

internal fun CharlarUiState.withoutMessage(id: Int): CharlarUiState =
    copy(messages = messages.filterNot { it.id == id })

internal fun CharlarUiState.block(id: Int): ChatMessage.Block? =
    messages.filterIsInstance<ChatMessage.Block>().firstOrNull { it.id == id }

internal fun CharlarUiState.query(id: Int): ChatMessage.Query? =
    messages.filterIsInstance<ChatMessage.Query>().firstOrNull { it.id == id }

internal fun CharlarUiState.withQueryMode(id: Int, mode: EffortMode): CharlarUiState = copy(
    messages = messages.map {
        if (it is ChatMessage.Query && it.id == id) it.copy(mode = mode) else it
    }
)

/** The query of a block that can be asked again (a failure or the unavailable banner), unless a run is on. */
internal fun CharlarUiState.queryToRerun(blockId: Int): ChatMessage.Query? {
    val block = block(blockId) ?: return null
    val again = block.body is BlockBody.Failed || block.body is BlockBody.Unavailable
    return if (busy || !again) null else query(block.queryId)
}
