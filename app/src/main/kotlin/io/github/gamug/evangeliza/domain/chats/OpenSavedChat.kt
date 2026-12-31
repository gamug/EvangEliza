package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordMarker
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.CheckCitations
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.SentVerses
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.reading.passageReference
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import io.github.gamug.evangeliza.domain.search.QueryWords
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

private const val TAG = "OpenSavedChat"

/** A saved chat rebuilt for the screen: the [mode] to restore and [lastPosition], after which a new message goes. */
data class RestoredChat(
    val conversationId: Long,
    val mode: EffortMode,
    val lastPosition: Int,
    val exchanges: List<RestoredExchange>
)

/** A question at [position], asked in [mode]; [reply] is null when it was saved alone (a missing reference). */
data class RestoredExchange(
    val position: Int,
    val text: String,
    val mode: EffortMode,
    val reply: RestoredReply?
)

/** A reply at [position], written for [version], rebuilt as the answer the Reader saw. */
data class RestoredReply(val position: Int, val version: VersionInfo, val answer: EffortAnswer)

/** How opening a saved chat ended. A [Failed] code is only for the log; the Reader sees "No se pudo abrir el chat". */
sealed interface OpenOutcome {
    data class Opened(val chat: RestoredChat) : OpenOutcome

    data class Failed(val code: ErrorCode) : OpenOutcome
}

/** The saved chats of the app: [saved] writes them and [opener] reads one back (WI-032). */
class ChatStore(val saved: SavedChats, val opener: OpenSavedChat)

/** The Bible text that one stored version gives to a chat: its book names and the verses the chat names. */
private class VersionText(
    val info: VersionInfo,
    val names: Map<Int, String>,
    val texts: Map<VerseId, String>
)

/**
 * Domain layer: opens a saved chat (adr-025). The chat is read alone first; then every stored version must be on the
 * phone, and its book names and the text of the verses the chat names are read once. Each reply is rebuilt as the
 * [EffortAnswer] it was: an answer is checked again with only its stored verses, cards read their verses again and
 * their marks come from the question. Nothing is searched or sent. Log fields hold codes and counts only.
 */
class OpenSavedChat(
    private val chats: ChatRepository,
    private val reading: ReadingRepository,
    private val logger: AppLogger,
    private val io: CoroutineDispatcher
) {
    suspend operator fun invoke(id: Long): OpenOutcome = try {
        val opened = chats.open(id)
        if (opened == null) {
            logger.warn(TAG, "the chat does not exist")
            OpenOutcome.Failed(ErrorCode.VALIDATION)
        } else {
            restore(opened)
        }
    } catch (e: DomainException) {
        logger.warn(TAG, "the chat could not be read", mapOf("code" to e.code.name), e)
        OpenOutcome.Failed(e.code)
    }

    private suspend fun restore(opened: OpenedChat): OpenOutcome {
        val codes = opened.messages.mapNotNull { it.versionCode }.distinct()
        val installed = if (codes.isEmpty()) {
            emptyMap()
        } else {
            reading.versions().associateBy {
                it.code
            }
        }
        val missing = codes.count { it !in installed }
        if (missing > 0) {
            logger.warn(
                TAG,
                "a version of the chat is not on the phone",
                mapOf("versions" to missing)
            )
            return OpenOutcome.Failed(ErrorCode.DATA_DAMAGED)
        }
        val versions = codes.associateWith { code ->
            val ids = opened.messages.filter {
                it.versionCode == code
            }.flatMap { it.verses }.distinct()
            val names = reading.books(code).associate { it.number to it.name }
            VersionText(installed.getValue(code), names, reading.verseTexts(code, ids))
        }
        val restored = withContext(io) { exchangesOf(opened.messages, versions) }
        val mode = opened.conversation.mode.takeIf { it.selectable } ?: EffortMode.BUSCAR
        return OpenOutcome.Opened(
            RestoredChat(opened.conversation.id, mode, opened.lastPosition, restored)
        )
    }

    private fun exchangesOf(
        messages: List<ChatMessage>,
        versions: Map<String, VersionText>
    ): List<RestoredExchange> {
        val exchanges = mutableListOf<RestoredExchange>()
        var skipped = 0
        messages.sortedBy { it.position }.forEach { message ->
            val last = exchanges.lastOrNull()
            if (message.role == MessageRole.USER) {
                exchanges.add(
                    RestoredExchange(message.position, message.content, EffortMode.BUSCAR, null)
                )
            } else if (last == null || last.reply != null) {
                skipped++
            } else {
                val reply = replyOf(message, last.text, versions)
                if (reply == null) skipped++
                exchanges[exchanges.lastIndex] = last.copy(mode = modeOf(message), reply = reply)
            }
        }
        if (skipped >
            0
        ) {
            logger.warn(
                TAG,
                "replies that cannot be shown skipped",
                mapOf("skipped" to skipped)
            )
        }
        return exchanges
    }

    // The mode of a question follows from its reply (WI-032): an answer and "no verses" come from Buscar en detalle.
    private fun modeOf(reply: ChatMessage): EffortMode =
        if (reply.role == MessageRole.ASSISTANT || reply.content == ChatContent.NO_VERSES) {
            EffortMode.BUSCAR_EN_DETALLE
        } else {
            EffortMode.BUSCAR
        }

    private fun replyOf(
        message: ChatMessage,
        question: String,
        versions: Map<String, VersionText>
    ): RestoredReply? {
        val version = message.versionCode?.let { versions[it] } ?: return null
        val answer = when (message.role) {
            MessageRole.ASSISTANT -> detalle(message, version)
            MessageRole.RESULTS -> cards(message, question, version)
            MessageRole.EMPTY -> empty(message.content, version.info)
            MessageRole.USER -> null
        }
        return answer?.let { RestoredReply(message.position, version.info, it) }
    }

    private fun detalle(message: ChatMessage, version: VersionText): EffortAnswer {
        val sent = SentVerses(
            version.info.code,
            message.verses.mapNotNull { id -> version.texts[id]?.let { Verse(id, it) } }
        )
        val raw = ChatAnswer(message.content, message.truncated)
        return EffortAnswer.Detalle(version.info, CheckCitations(raw, sent), version.names, raw)
    }

    // The limit is the number of cards: a list that was cut shows exactly its limit.
    private fun cards(message: ChatMessage, question: String, version: VersionText): EffortAnswer? {
        val words = message.content == ChatContent.WORDS
        val first = message.verses.firstOrNull()
        val items = cardItems(message, QueryWords.of(question).toSet(), version, words)
        val cut = message.truncated
        val result = when {
            words -> BuscarResult.Words(version.info, items, cut, items.size)

            message.content == ChatContent.REFERENCE && first != null -> {
                val open = PassageTarget(first.book, first.chapter, first.verse)
                BuscarResult.Reference(version.info, open, items, cut, items.size)
            }

            else -> null
        }
        return result?.let { EffortAnswer.Buscar(it) }
    }

    private fun cardItems(
        message: ChatMessage,
        words: Set<String>,
        version: VersionText,
        exact: Boolean
    ): List<BuscarItem> = message.verses.mapNotNull { id ->
        version.texts[id]?.let { text ->
            val marks = if (exact) WordMarker.marks(text, words) else emptyList()
            val runs = listOf(id.verse..id.verse)
            val reference = passageReference(version.names[id.book].orEmpty(), id.chapter, runs)
            BuscarItem(id, reference, text, marks, exactMatch = exact)
        }
    }

    private fun empty(content: String, info: VersionInfo): EffortAnswer? = when (content) {
        ChatContent.NO_RESULTS -> EffortAnswer.Buscar(
            BuscarResult.Words(info, emptyList(), false, 0)
        )

        ChatContent.TOO_MANY_WORDS -> EffortAnswer.Buscar(BuscarResult.TooManyWords(info))

        ChatContent.NO_VERSES -> EffortAnswer.NoVerses

        else -> null
    }
}
