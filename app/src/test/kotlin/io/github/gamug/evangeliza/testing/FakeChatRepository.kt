package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.chats.AddResult
import io.github.gamug.evangeliza.domain.chats.ChatMessage
import io.github.gamug.evangeliza.domain.chats.ChatRepository
import io.github.gamug.evangeliza.domain.chats.OpenedChat
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.search.EffortMode
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.CompletableDeferred

/**
 * Test helper: an in-memory store of saved chats. An add can wait on [gate], fail for every
 * exchange ([failure]), fail for the exchanges whose title is in [failingTitles], and the check
 * that a chat exists can fail ([failExists]). It keeps the messages, titles and modes it saves.
 */
class FakeChatRepository : ChatRepository {
    val started = mutableListOf<String>()
    val finished = mutableListOf<String>()
    val chats = mutableSetOf<Long>()
    val messages = mutableMapOf<Long, MutableList<ChatMessage>>()
    val titles = mutableMapOf<Long, String>()
    val modes = mutableMapOf<Long, EffortMode>()
    val failingTitles = mutableSetOf<String>()
    var gate: CompletableDeferred<Unit>? = null
    var failure: ErrorCode? = null
    var failExists = false

    /** A deletion of one chat or of all chats waits for this before it writes. */
    var deleteGate: CompletableDeferred<Unit>? = null

    /** How many deletions (of one chat or of all) started. */
    var deleteCalls = 0
        private set

    /** A rename waits for this before it writes; [renameCalls] counts the renames that started. */
    var renameGate: CompletableDeferred<Unit>? = null
    var renameCalls = 0
        private set

    /** Opening fails with this code while it is set; [openGate] makes an open wait. */
    var failOpen: ErrorCode? = null
    var openGate: CompletableDeferred<Unit>? = null

    /** The gated read ends even when its job was cancelled, like a blocking read that cannot be interrupted. */
    var openIgnoresCancel = false
    var opened = 0
        private set

    /** The list fails with this code while it is set; [listGate] makes a read wait. [listed] counts the reads. */
    var failList: ErrorCode? = null
    var listGate: CompletableDeferred<Unit>? = null
    var listed = 0
        private set
    val updated = mutableMapOf<Long, Long>()
    val unknownModes = mutableSetOf<Long>()
    private var nextId = 1L

    override suspend fun add(conversationId: Long?, exchange: SavedExchange, at: Long): AddResult {
        started.add(exchange.title)
        gate?.await()
        failure?.let { throw DomainException(it, "write failed") }
        if (exchange.title in
            failingTitles
        ) {
            throw DomainException(ErrorCode.STORAGE, "write failed")
        }
        val id = conversationId ?: nextId++.also { chats.add(it) }
        if (id !in chats) return AddResult.Gone
        finished.add(exchange.title)
        messages.getOrPut(id) { mutableListOf() }.addAll(exchange.messages)
        titles.putIfAbsent(id, exchange.title)
        modes[id] = exchange.mode
        updated[id] = at
        return AddResult.Added(id)
    }

    override suspend fun list(): List<SavedConversation> {
        listed++
        listGate?.await()
        failList?.let { throw DomainException(it, "read failed") }
        val newestFirst = compareByDescending<Long> { updated[it] ?: 1L }.thenByDescending { it }
        return chats.sortedWith(newestFirst)
            .map { id ->
                SavedConversation(
                    id,
                    titles[id].orEmpty(),
                    modes[id] ?: EffortMode.BUSCAR,
                    modeKnown = id !in unknownModes,
                    createdAt = updated[id] ?: 1L,
                    updatedAt = updated[id] ?: 1L
                )
            }
    }

    override suspend fun open(id: Long): OpenedChat? {
        opened++
        if (openIgnoresCancel) {
            openGate?.let { gate ->
                suspendCoroutine { next -> gate.invokeOnCompletion { next.resume(Unit) } }
            }
        } else {
            openGate?.await()
        }
        failOpen?.let { throw DomainException(it, "read failed") }
        if (id !in chats) return null
        val rows = messages[id].orEmpty().sortedBy { it.position }
        val conversation = SavedConversation(
            id,
            titles[id].orEmpty(),
            modes[id] ?: EffortMode.BUSCAR,
            modeKnown = true,
            createdAt = 1L,
            updatedAt = 1L
        )
        return OpenedChat(conversation, rows, rows.maxOfOrNull { it.position } ?: -1)
    }

    /** Stores a chat that was saved earlier; returns its id. */
    fun seed(title: String, mode: EffortMode, rows: List<ChatMessage>, updatedAt: Long = 1L): Long {
        val id = nextId++
        chats.add(id)
        messages[id] = rows.toMutableList()
        titles[id] = title
        modes[id] = mode
        updated[id] = updatedAt
        return id
    }

    override suspend fun rename(id: Long, title: String): Boolean {
        renameCalls++
        renameGate?.await()
        failure?.let { throw DomainException(it, "write failed") }
        if (id !in chats) return false
        titles[id] = title
        return true
    }

    override suspend fun delete(id: Long): Boolean {
        deleteCalls++
        deleteGate?.await()
        failure?.let { throw DomainException(it, "write failed") }
        return chats.remove(id)
    }

    override suspend fun deleteAll() {
        deleteCalls++
        deleteGate?.await()
        failure?.let { throw DomainException(it, "write failed") }
        chats.clear()
    }

    override suspend fun count(): Int {
        failList?.let { throw DomainException(it, "read failed") }
        return chats.size
    }

    override suspend fun exists(id: Long): Boolean {
        if (failExists) throw DomainException(ErrorCode.STORAGE, "read failed")
        return id in chats
    }
}
