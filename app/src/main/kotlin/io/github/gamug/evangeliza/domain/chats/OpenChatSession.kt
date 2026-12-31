package io.github.gamug.evangeliza.domain.chats

/** How [OpenChatSession.save] ended. */
enum class SessionSave {
    /** Nothing is left to save: every exchange was stored or dropped (the switch is off). */
    DONE,

    /** At least one exchange could not be stored; it is held for the next save. */
    FAILED,

    /** The chat was deleted: nothing was written, it was not created again, and nothing is held. */
    GONE
}

/**
 * Domain layer: the saving of one open chat. It knows the conversation id (null until the first exchange is stored)
 * and holds the exchanges that could not be stored. Calls must not overlap: the caller runs them one at a time.
 * Each held exchange is stored in its own transaction, oldest first; one that keeps failing does not block the
 * others. A deleted chat is never created again.
 */
class OpenChatSession(private val saved: SavedChats, conversationId: Long?) {
    var conversationId: Long? = conversationId
        private set

    private val held = mutableListOf<SavedExchange>()

    /** The number of exchanges that are waiting for a save to work. */
    val missing: Int get() = held.size

    /** Stores the held exchanges and then [exchange], if any. A null [exchange] only tries the held ones again. */
    suspend fun save(exchange: SavedExchange?): SessionSave {
        val pending = held + listOfNotNull(exchange)
        held.clear()
        pending.forEach { next ->
            when (val outcome = saved.add(conversationId, next)) {
                is SaveOutcome.Saved -> conversationId = outcome.conversationId

                is SaveOutcome.Failed -> held.add(next)

                SaveOutcome.NotSaved -> Unit

                SaveOutcome.Gone -> if (conversationId != null) {
                    held.clear()
                    return SessionSave.GONE
                }
            }
        }
        return if (held.isEmpty()) SessionSave.DONE else SessionSave.FAILED
    }
}
