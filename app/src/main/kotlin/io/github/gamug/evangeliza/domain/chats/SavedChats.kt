package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.error
import io.github.gamug.evangeliza.domain.info
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "SavedChats"
private const val ANNOUNCEMENTS_KEPT = 16

/** How saving an exchange ended. */
sealed interface SaveOutcome {
    data class Saved(val conversationId: Long) : SaveOutcome

    /** The switch is off or could not be read: nothing was written. */
    data object NotSaved : SaveOutcome

    /** The chat was deleted: nothing was written and it was not created again. */
    data object Gone : SaveOutcome

    data class Failed(val code: ErrorCode) : SaveOutcome
}

/** How a rename or a deletion ended. */
sealed interface ChangeOutcome {
    data object Done : ChangeOutcome

    data object Gone : ChangeOutcome

    data class Failed(val code: ErrorCode) : ChangeOutcome
}

/** A deletion that succeeded, announced to every open screen. */
sealed interface Deletion {
    data class One(val conversationId: Long) : Deletion

    data object All : Deletion
}

/**
 * Domain layer: every write of the saved chats. One instance is shared, so writes run one at a
 * time and the switch is read inside the same lock as the write: its value when the reply arrives
 * decides. A write completes even if its caller is cancelled. Log fields hold codes and counts
 * only, never a title, a question, an answer or a verse.
 */
class SavedChats(
    private val repository: ChatRepository,
    private val history: HistorySetting,
    private val logger: AppLogger,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val writes = Mutex()
    private val _deletions = MutableSharedFlow<Deletion>(
        extraBufferCapacity = ANNOUNCEMENTS_KEPT,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** Emits after each deletion that was stored; it never suspends a write, so a slow collector loses the oldest. */
    val deletions: SharedFlow<Deletion> = _deletions.asSharedFlow()
    private val _changes = MutableStateFlow(0L)

    /**
     * Grows by one inside the lock after each write that was stored (a save, a rename, a deletion), never for a
     * switch that is off, a chat that is gone or a failure. It never suspends a write; a list that follows it reads
     * again on each new value.
     */
    val changes: StateFlow<Long> = _changes.asStateFlow()

    /** Saves [exchange] into the chat [conversationId], or into a new chat when it is null. */
    suspend fun add(conversationId: Long?, exchange: SavedExchange): SaveOutcome =
        guarded("add", SaveOutcome::Failed) {
            if (history.current() != HistoryState.ON) {
                logger.info(TAG, "exchange not saved", mapOf("switch" to history.state.value.name))
                SaveOutcome.NotSaved
            } else {
                when (val added = repository.add(conversationId, exchange, now())) {
                    is AddResult.Added -> {
                        _changes.update { it + 1 }
                        SaveOutcome.Saved(added.conversationId)
                    }

                    AddResult.Gone -> SaveOutcome.Gone
                }
            }
        }

    suspend fun rename(id: Long, title: String): ChangeOutcome =
        guarded("rename", ChangeOutcome::Failed) {
            if (repository.rename(id, title)) {
                _changes.update { it + 1 }
                ChangeOutcome.Done
            } else {
                ChangeOutcome.Gone
            }
        }

    suspend fun delete(id: Long): ChangeOutcome = guarded("delete", ChangeOutcome::Failed) {
        if (repository.delete(id)) {
            _changes.update { it + 1 }
            _deletions.tryEmit(Deletion.One(id))
            ChangeOutcome.Done
        } else {
            ChangeOutcome.Gone
        }
    }

    suspend fun deleteAll(): ChangeOutcome = guarded("delete_all", ChangeOutcome::Failed) {
        repository.deleteAll()
        _changes.update { it + 1 }
        _deletions.tryEmit(Deletion.All)
        ChangeOutcome.Done
    }

    /** True when the chat is stored. A check that fails reads as deleted, and only its code is logged. */
    suspend fun isStored(id: Long): Boolean = try {
        repository.exists(id)
    } catch (e: DomainException) {
        logger.error(TAG, "chat check failed", mapOf("code" to e.code.name), e)
        false
    }

    private suspend fun <T> guarded(
        operation: String,
        failed: (ErrorCode) -> T,
        block: suspend () -> T
    ): T = try {
        withContext(NonCancellable) { writes.withLock { block() } }
    } catch (e: DomainException) {
        logger.error(
            TAG,
            "chat write failed",
            mapOf("operation" to operation, "code" to e.code.name),
            e
        )
        failed(e.code)
    }
}
