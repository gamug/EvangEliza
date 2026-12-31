package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.CheckedAnswer
import io.github.gamug.evangeliza.domain.charlar.Citation
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.settings.AiNoticeStatus
import io.github.gamug.evangeliza.ui.navigation.PassageLink

/** What the Charlar screen shows: the chat so far, the field and the mode of the next message. */
data class CharlarUiState(
    val mode: EffortMode = EffortMode.BUSCAR,
    val draft: String = "",
    val versionName: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val busy: Boolean = false,
    /**
     * Counts every draft set from outside the field: one that came from another tab, and the field cleared by an
     * AI question. The field takes [draft] again each time it grows.
     */
    val arrivals: Int = 0,
    /** The download card of the version being read; see [visibleDownloadCard]. */
    val download: DownloadCard? = null,
    /** The notice "Antes de preguntar"; no question goes to an AI mode while it is [AiNoticeStatus.UNKNOWN]. */
    val notice: AiNoticeStatus = AiNoticeStatus.UNKNOWN,
    /** The sheet that is open over the chat, if any; it belongs to the view model so it survives a rotation. */
    val sheet: ChatSheet? = null,
    /** The notice over the field when a reply could not be saved (answer 73); it outlives a change of chat. */
    val failure: ChatFailure? = null,
    /** Counts every saved chat that opened; the log scrolls to its last message each time it grows (answer 75). */
    val openings: Int = 0,
    /** The id of the saved chat that is open; null for a new chat and until its first save is stored (WI-032). */
    val conversationId: Long? = null,
    /**
     * Set by the screen, not by the model: while the drawer is open the field cannot hold the focus. Clearing the
     * focus is not enough before Android 9, where the system gives it straight back and brings the keyboard.
     */
    val drawerOpen: Boolean = false
)

/** A failure shown as a notice with Reintentar; [attempt] grows with each one, so a repeat shows again. */
sealed interface ChatFailure {
    /** The replies could not be saved. */
    data class Save(val attempt: Int) : ChatFailure

    /** The saved chat [conversationId] could not be opened (answer 71); the current chat stays. */
    data class Open(val conversationId: Long, val attempt: Int) : ChatFailure
}

/** A sheet over the chat (WI-031): [blockId] is the block whose answer it shows. */
sealed interface ChatSheet {
    val blockId: Int

    /** The preview of one [citation] of the answer. */
    data class Preview(override val blockId: Int, val citation: Citation) : ChatSheet

    /** The sheet of the whole answer, with Copiar and Compartir. */
    data class Answer(override val blockId: Int) : ChatSheet
}

/** True when the mode sends the question to the AI provider. */
internal val EffortMode.usesAi: Boolean get() = this != EffortMode.BUSCAR

/** The send button and the keyboard action work: a letter or digit, no run on, and the notice known in an AI mode. */
internal val CharlarUiState.canSend: Boolean
    get() = !busy && draft.any { it.isLetterOrDigit() } &&
        (!mode.usesAi || notice != AiNoticeStatus.UNKNOWN)

/** The notice card shows in an AI mode until the Reader acknowledges it, never in Buscar. */
internal val CharlarUiState.showsNotice: Boolean
    get() = mode.usesAi && notice == AiNoticeStatus.PENDING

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

    /** Buscar en detalle is at [phase]; the line of the phase shows. */
    data class Waiting(val phase: DetallePhase) : BlockBody

    /** The checked answer; [books] are the names of the books of its version. */
    data class Answer(val answer: CheckedAnswer, val books: Map<Int, String>) : BlockBody

    data object NoVerses : BlockBody

    /** An AI run failed with [code]. */
    data class AnswerFailed(val code: ErrorCode) : BlockBody

    /** The local search cannot run, or the [mode] is not built yet (Pensamiento profundo). */
    data class Unavailable(val mode: EffortMode) : BlockBody
}

/** One-shot things the screen does once, apart from drawing the state. */
sealed interface CharlarEvent {
    data class OpenPassage(val link: PassageLink) : CharlarEvent

    data object FocusField : CharlarEvent

    data class ModeAnnounced(val mode: EffortMode) : CharlarEvent

    data class DownloadAnnounced(val announcement: DownloadAnnouncement) : CharlarEvent

    /** An AI question was sent: the screen clears what it said before. */
    data object AnswerAwaited : CharlarEvent

    /** The answer is on the screen: it is read aloud once. */
    data object AnswerReady : CharlarEvent

    /** A saved chat is open, or was tapped while open: the drawer closes. */
    data object ChatOpened : CharlarEvent
}

/** The download card only shows in an AI mode, after the notice: Buscar needs no download. */
internal fun CharlarUiState.visibleDownloadCard(): DownloadCard? = download?.takeIf {
    mode.usesAi && notice == AiNoticeStatus.SEEN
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
    val again = block.body is BlockBody.Failed || block.body is BlockBody.Unavailable ||
        block.body is BlockBody.AnswerFailed
    return if (busy || !again) null else query(block.queryId)
}

/** The last message is a failure or an unavailable banner; the log scrolls down to it. */
internal val CharlarUiState.endsInBanner: Boolean
    get() = when ((messages.lastOrNull() as? ChatMessage.Block)?.body) {
        is BlockBody.AnswerFailed, is BlockBody.Unavailable -> true
        else -> false
    }

/** The field takes [text] only when the Reader has written nothing in it. */
internal fun CharlarUiState.withDraftIfEmpty(text: String): CharlarUiState =
    if (draft.isBlank()) copy(draft = text, arrivals = arrivals + 1) else this
