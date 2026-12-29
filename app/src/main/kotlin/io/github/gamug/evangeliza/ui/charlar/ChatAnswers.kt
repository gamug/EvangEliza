package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.navigation.PassageLink

/** The body a block shows for this answer; null when nothing stays below the bubble. */
internal fun EffortAnswer.toBody(): BlockBody? = when (this) {
    is EffortAnswer.Unavailable -> BlockBody.Unavailable(mode)
    is EffortAnswer.Buscar -> result.toBody()
    is EffortAnswer.Detalle -> BlockBody.Answer(answer, books)
    is EffortAnswer.NoVerses -> BlockBody.NoVerses
    is EffortAnswer.Failed -> BlockBody.AnswerFailed(code)
}

private fun BuscarResult.toBody(): BlockBody? = when (this) {
    is BuscarResult.Words -> cardsOrNone(items.isEmpty(), BlockBody.Cards(items, cutOff, limit))
    is BuscarResult.Reference -> cardsOrNone(items.isEmpty(), BlockBody.Cards(items, cutOff, limit))
    is BuscarResult.TooManyWords -> BlockBody.TooManyWords
    is BuscarResult.Failed -> BlockBody.Failed
    is BuscarResult.MissingReference -> null
}

private fun cardsOrNone(empty: Boolean, cards: BlockBody.Cards): BlockBody =
    if (empty) BlockBody.NoResults else cards

/** The passage the reader opens for this answer, if it is a reference. */
internal fun EffortAnswer.passageLink(): PassageLink? = when (val answer = this) {
    is EffortAnswer.Buscar -> when (val result = answer.result) {
        is BuscarResult.Reference -> PassageLink(result.open, flash = result.open.verse != null)
        is BuscarResult.MissingReference -> PassageLink(result.open, flash = false)
        else -> null
    }

    is EffortAnswer.Detalle, is EffortAnswer.NoVerses, is EffortAnswer.Failed,
    is EffortAnswer.Unavailable -> null
}

/** The version the answer was searched in, when it names one. */
internal fun EffortAnswer.searchedVersion(): VersionInfo? = when (this) {
    is EffortAnswer.Buscar -> result.version
    is EffortAnswer.Detalle -> version
    else -> null
}

/**
 * The state once [blockId] has its [answer]; a null answer is a failure to read the version (an unexpected
 * failure in an AI [mode]), and an answer that shows nothing (a missing passage) leaves only the bubble.
 */
internal fun CharlarUiState.answered(
    blockId: Int,
    mode: EffortMode,
    answer: EffortAnswer?
): CharlarUiState {
    val unreadable = if (mode.usesAi) {
        BlockBody.AnswerFailed(
            ErrorCode.UNKNOWN
        )
    } else {
        BlockBody.Failed
    }
    val body = if (answer == null) unreadable else answer.toBody()
    val version = answer?.searchedVersion()
    val labelled = block(blockId)?.let { block ->
        version?.let { block.copy(versionCode = it.code, versionName = it.name) }
    }?.let { withBlock(it) } ?: this
    val shown = if (body ==
        null
    ) {
        labelled.withoutMessage(blockId)
    } else {
        labelled.withBody(blockId, body)
    }
    return shown.copy(busy = false)
}
