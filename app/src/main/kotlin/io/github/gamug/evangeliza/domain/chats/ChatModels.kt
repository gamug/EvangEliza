package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.search.EffortMode

/** Domain layer: what a saved message is (adr-025). The [code] is what the store keeps. */
enum class MessageRole(val code: String) {
    USER("user"),
    ASSISTANT("assistant"),
    RESULTS("results"),
    EMPTY("empty")
}

/**
 * A message of a chat. [position] only grows inside a chat and may have gaps. [verses] are the
 * distinct verses an answer names, or the ones that Buscar cards show; no verse text is kept.
 */
data class ChatMessage(
    val position: Int,
    val role: MessageRole,
    val content: String,
    val versionCode: String? = null,
    val truncated: Boolean = false,
    val verses: List<VerseId> = emptyList()
)

/** A question and its final reply, saved together. [title] names the chat when it is created. */
data class SavedExchange(val title: String, val mode: EffortMode, val messages: List<ChatMessage>)

/**
 * A row of the list of saved chats. A [mode] the app does not know reads as Buscar, with
 * [modeKnown] false.
 */
data class SavedConversation(
    val id: Long,
    val title: String,
    val mode: EffortMode,
    val modeKnown: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * A saved chat with its messages in order of position; messages of an unknown role are left out. [lastPosition] is
 * the highest position of every row, unknown roles included, or -1 for a chat without rows: a chat that continues
 * takes the positions after it.
 */
data class OpenedChat(
    val conversation: SavedConversation,
    val messages: List<ChatMessage>,
    val lastPosition: Int
)

/** How adding an exchange to the store ended. */
sealed interface AddResult {
    data class Added(val conversationId: Long) : AddResult

    /** The chat was deleted meanwhile; nothing was written. */
    data object Gone : AddResult
}
