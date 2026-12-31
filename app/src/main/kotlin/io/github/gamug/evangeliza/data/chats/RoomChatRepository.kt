package io.github.gamug.evangeliza.data.chats

import io.github.gamug.evangeliza.data.annotations.writeAtomically
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.entities.ConversationEntity
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.chats.AddResult
import io.github.gamug.evangeliza.domain.chats.ChatRepository
import io.github.gamug.evangeliza.domain.chats.OpenedChat
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.warn

private const val TAG = "RoomChatRepository"

/** Data layer: [ChatRepository] over Room. Log fields hold codes and counts only. */
class RoomChatRepository(private val database: EvangelizaDatabase, private val logger: AppLogger) :
    ChatRepository {
    private val dao = database.chatDao()
    private val reads = database.chatReadDao()

    override suspend fun add(conversationId: Long?, exchange: SavedExchange, at: Long): AddResult =
        database.writeAtomically {
            val mode = exchange.mode.storedCode()
            val id = when {
                conversationId == null ->
                    dao.insertConversation(ConversationEntity(0, exchange.title, at, at, mode))

                dao.touch(conversationId, mode, at) == 1 -> conversationId

                else -> return@writeAtomically AddResult.Gone
            }
            exchange.messages.forEach { message ->
                val messageId = dao.insertMessage(message.toRow(id, at))
                dao.insertVerses(message.verseRows(messageId))
            }
            AddResult.Added(id)
        }

    override suspend fun list(): List<SavedConversation> = limitedQuery {
        reads.conversations().map { it.toSaved() }
    }

    // One transaction, so a chat deleted meanwhile cannot show half of its rows.
    override suspend fun open(id: Long): OpenedChat? = database.writeAtomically {
        val conversation = reads.conversation(id) ?: return@writeAtomically null
        val read = readMessages(reads.messages(id), reads.verses(id))
        if (read.skipped > 0) {
            logger.warn(
                TAG,
                "messages of an unknown role skipped",
                mapOf("skipped" to read.skipped)
            )
        }
        OpenedChat(conversation.toSaved(), read.messages, read.lastPosition)
    }

    override suspend fun rename(id: Long, title: String): Boolean = database.writeAtomically {
        dao.rename(id, title) == 1
    }

    override suspend fun delete(id: Long): Boolean = database.writeAtomically {
        dao.delete(id) == 1
    }

    override suspend fun deleteAll() {
        database.writeAtomically { dao.deleteAll() }
    }

    override suspend fun count(): Int = limitedQuery { reads.count() }

    override suspend fun exists(id: Long): Boolean = limitedQuery { reads.exists(id) }
}
