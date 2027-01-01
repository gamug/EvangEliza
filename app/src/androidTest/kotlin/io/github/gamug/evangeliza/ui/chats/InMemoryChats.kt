package io.github.gamug.evangeliza.ui.chats

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.chats.AddResult
import io.github.gamug.evangeliza.domain.chats.ChatMessage
import io.github.gamug.evangeliza.domain.chats.ChatRepository
import io.github.gamug.evangeliza.domain.chats.OpenedChat
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.search.EffortMode
import kotlinx.coroutines.CompletableDeferred

/**
 * Test helper: saved chats in memory, newest first. Each of [failList], [failOpen], [failAdd] and [failDelete] makes
 * that read or write throw a storage error while it is true. A deletion waits for [deleteGate] before it writes.
 */
class InMemoryChats : ChatRepository {
    var failList = false
    var failOpen = false
    var failAdd = false
    var failDelete = false
    var failRename = false

    /** A rename waits for this before it writes. */
    var renameGate: CompletableDeferred<Unit>? = null

    /** How many renames started. */
    var renames = 0
        private set

    /** A deletion of one chat or of all chats waits for this before it writes. */
    var deleteGate: CompletableDeferred<Unit>? = null

    /** A read of a chat waits for this before it answers or fails. */
    var openGate: CompletableDeferred<Unit>? = null
    private val titles = mutableMapOf<Long, String>()
    private val modes = mutableMapOf<Long, EffortMode>()
    private val updated = mutableMapOf<Long, Long>()
    private val rows = mutableMapOf<Long, MutableList<ChatMessage>>()
    private var nextId = 1L

    override suspend fun add(conversationId: Long?, exchange: SavedExchange, at: Long): AddResult {
        if (failAdd) throw DomainException(ErrorCode.STORAGE, "write failed")
        val id = conversationId ?: nextId++
        if (conversationId != null && id !in titles) return AddResult.Gone
        titles.putIfAbsent(id, exchange.title)
        modes[id] = exchange.mode
        // Each save is later than the one before, so the order of the list does not depend on the clock.
        updated[id] = maxOf(at, (updated.values.maxOrNull() ?: 0L) + 1)
        rows.getOrPut(id) { mutableListOf() }.addAll(exchange.messages)
        return AddResult.Added(id)
    }

    override suspend fun list(): List<SavedConversation> {
        if (failList) throw DomainException(ErrorCode.STORAGE, "read failed")
        return titles.keys.sortedByDescending { updated.getValue(it) }.map(::conversation)
    }

    override suspend fun open(id: Long): OpenedChat? {
        openGate?.await()
        if (failOpen) throw DomainException(ErrorCode.STORAGE, "read failed")
        if (id !in titles) return null
        val messages = rows.getValue(id).sortedBy { it.position }
        return OpenedChat(conversation(id), messages, messages.maxOfOrNull { it.position } ?: -1)
    }

    override suspend fun rename(id: Long, title: String): Boolean {
        renames++
        renameGate?.await()
        if (failRename) throw DomainException(ErrorCode.STORAGE, "write failed")
        if (id !in titles) return false
        titles[id] = title
        return true
    }

    override suspend fun delete(id: Long): Boolean {
        deleteGate?.await()
        if (failDelete) throw DomainException(ErrorCode.STORAGE, "write failed")
        if (id !in titles) return false
        forget(id)
        return true
    }

    override suspend fun deleteAll() {
        deleteGate?.await()
        if (failDelete) throw DomainException(ErrorCode.STORAGE, "write failed")
        titles.keys.toList().forEach(::forget)
    }

    override suspend fun count(): Int {
        if (failList) throw DomainException(ErrorCode.STORAGE, "read failed")
        return titles.size
    }

    override suspend fun exists(id: Long) = id in titles

    private fun forget(id: Long) {
        titles.remove(id)
        modes.remove(id)
        updated.remove(id)
        rows.remove(id)
    }

    private fun conversation(id: Long) = SavedConversation(
        id,
        titles.getValue(id),
        modes.getValue(id),
        modeKnown = true,
        createdAt = updated.getValue(id),
        updatedAt = updated.getValue(id)
    )
}
