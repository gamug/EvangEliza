package io.github.gamug.evangeliza.data.chats

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.entities.ConversationEntity
import io.github.gamug.evangeliza.data.db.entities.MessageEntity
import io.github.gamug.evangeliza.data.db.entities.MessageVerseEntity
import io.github.gamug.evangeliza.domain.chats.ChatMessage
import io.github.gamug.evangeliza.domain.chats.MessageRole
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.domain.search.EffortMode

/** The text the store keeps for a mode (adr-025). */
internal fun EffortMode.storedCode(): String = when (this) {
    EffortMode.BUSCAR -> "buscar"
    EffortMode.BUSCAR_EN_DETALLE -> "buscar_en_detalle"
    EffortMode.PENSAMIENTO_PROFUNDO -> "pensamiento_profundo"
}

private fun modeOrNull(code: String): EffortMode? = EffortMode.entries.firstOrNull {
    it.storedCode() == code
}

/** A mode the app does not know reads as Buscar, with `modeKnown` false. */
internal fun ConversationEntity.toSaved(): SavedConversation {
    val known = modeOrNull(mode)
    return SavedConversation(
        id = id,
        title = title,
        mode = known ?: EffortMode.BUSCAR,
        modeKnown = known != null,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

internal fun ChatMessage.toRow(conversationId: Long, at: Long) = MessageEntity(
    id = 0,
    conversationId = conversationId,
    position = position,
    role = role.code,
    content = content,
    createdAt = at,
    versionCode = versionCode,
    truncated = truncated
)

/** One row per distinct verse; the version is the one of the message (adr-025). */
internal fun ChatMessage.verseRows(messageId: Long): List<MessageVerseEntity> =
    verses.distinct().map { MessageVerseEntity(messageId, it.toString(), versionCode.orEmpty()) }

/**
 * The messages that have a known role, in the order given; the count of the others is [skipped]. [lastPosition] is
 * the highest position of all the rows, or -1 when there are none.
 */
internal class ReadMessages(
    val messages: List<ChatMessage>,
    val skipped: Int,
    val lastPosition: Int
)

internal fun readMessages(
    rows: List<MessageEntity>,
    verses: List<MessageVerseEntity>
): ReadMessages {
    val byMessage = verses.groupBy { it.messageId }
    val known = rows.mapNotNull { row ->
        val role = MessageRole.entries.firstOrNull { it.code == row.role } ?: return@mapNotNull null
        ChatMessage(
            position = row.position,
            role = role,
            content = row.content,
            versionCode = row.versionCode,
            truncated = row.truncated,
            verses = byMessage[row.id].orEmpty()
                .mapNotNull { runCatching { VerseId.parse(it.verseId) }.getOrNull() }
                .sorted()
        )
    }
    return ReadMessages(known, rows.size - known.size, rows.maxOfOrNull { it.position } ?: -1)
}
