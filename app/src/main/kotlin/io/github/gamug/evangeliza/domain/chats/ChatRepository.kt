package io.github.gamug.evangeliza.domain.chats

/** Domain layer: the saved chats. Failures are thrown as DomainException. */
interface ChatRepository {
    /**
     * Saves [exchange] in one transaction, at [at]. Without [conversationId] a chat is created,
     * titled by the exchange; with one the chat gets the exchange and its mode and `updated_at`
     * change. A chat that does not exist is never created: the result is [AddResult.Gone].
     */
    suspend fun add(conversationId: Long?, exchange: SavedExchange, at: Long): AddResult

    /** Newest first by `updated_at`. */
    suspend fun list(): List<SavedConversation>

    /** The chat with its messages, or null when it does not exist. */
    suspend fun open(id: Long): OpenedChat?

    /** False when the chat does not exist. Opening and renaming do not change `updated_at`. */
    suspend fun rename(id: Long, title: String): Boolean

    /** One statement; the foreign keys remove the messages and their verses. False if absent. */
    suspend fun delete(id: Long): Boolean

    suspend fun deleteAll()

    suspend fun count(): Int

    suspend fun exists(id: Long): Boolean
}
