package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.QuestionText
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode

/** The content codes of adr-025 for the messages that hold no text of their own. */
object ChatContent {
    const val WORDS = "words"
    const val REFERENCE = "reference"
    const val NO_RESULTS = "no_results"
    const val TOO_MANY_WORDS = "too_many_words"
    const val NO_VERSES = "no_verses"
}

/** A question of the open chat: its [position], its reply's [replyPosition], its [text] as typed and its [mode]. */
data class AskedQuestion(
    val position: Int,
    val replyPosition: Int,
    val text: String,
    val mode: EffortMode
)

/**
 * Domain layer: what is saved for [answer] to [asked], or null when nothing is: a failure, the banner "La búsqueda no
 * está disponible" and a search that could not read the version are never saved. A question whose reference the version
 * lacks is saved alone. The question has no version; each reply names the version it was written for, and a reply
 * that names none (no verses) takes [versionCode], the version of the run.
 */
fun exchangeOf(asked: AskedQuestion, answer: EffortAnswer, versionCode: String): SavedExchange? {
    val replies = when (answer) {
        is EffortAnswer.Detalle -> listOf(assistant(asked, answer))
        is EffortAnswer.NoVerses -> listOf(empty(asked, ChatContent.NO_VERSES, versionCode))
        is EffortAnswer.Buscar -> buscarReplies(asked, answer.result)
        is EffortAnswer.Failed, is EffortAnswer.Unavailable -> null
    }
    val question = ChatMessage(asked.position, MessageRole.USER, asked.text)
    return replies?.let {
        SavedExchange(QuestionText.oneLine(asked.text), asked.mode, listOf(question) + it)
    }
}

private fun buscarReplies(asked: AskedQuestion, result: BuscarResult): List<ChatMessage>? =
    when (result) {
        is BuscarResult.Words ->
            listOf(cards(asked, ChatContent.WORDS, result.version, result.items, result.cutOff))

        is BuscarResult.Reference ->
            listOf(cards(asked, ChatContent.REFERENCE, result.version, result.items, result.cutOff))

        is BuscarResult.TooManyWords ->
            listOf(empty(asked, ChatContent.TOO_MANY_WORDS, result.version.code))

        is BuscarResult.MissingReference -> emptyList()

        is BuscarResult.Failed -> null
    }

private fun assistant(asked: AskedQuestion, answer: EffortAnswer.Detalle) = ChatMessage(
    position = asked.replyPosition,
    role = MessageRole.ASSISTANT,
    content = answer.raw.text,
    versionCode = answer.version.code,
    truncated = answer.raw.truncated,
    verses = answer.answer.citations.flatMap { citation ->
        citation.verses.map { it.id }
    }.distinct()
)

private fun cards(
    asked: AskedQuestion,
    kind: String,
    version: VersionInfo,
    items: List<BuscarItem>,
    cutOff: Boolean
) = if (items.isEmpty()) {
    empty(asked, ChatContent.NO_RESULTS, version.code)
} else {
    ChatMessage(
        position = asked.replyPosition,
        role = MessageRole.RESULTS,
        content = kind,
        versionCode = version.code,
        truncated = cutOff,
        verses = items.map { it.id }.distinct()
    )
}

private fun empty(asked: AskedQuestion, content: String, versionCode: String) =
    ChatMessage(asked.replyPosition, MessageRole.EMPTY, content, versionCode)
