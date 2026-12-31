package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.charlar.Citation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Opens and closes the sheets over the chat (WI-031). A sheet opens only for a block that holds an answer; the open
 * sheet is part of the state, so a rotation keeps it.
 */
internal class ChatSheetModel(private val state: MutableStateFlow<CharlarUiState>) {
    /** A tap on a verified chip: the preview of [citation] of the answer in [block]. */
    fun preview(citation: Citation, block: ChatMessage.Block) =
        open(block) { ChatSheet.Preview(block.id, citation) }

    /** A tap on "Acciones de la respuesta": the sheet of the answer in [block]. */
    fun answer(block: ChatMessage.Block) = open(block) { ChatSheet.Answer(block.id) }

    fun close() = state.update { it.copy(sheet = null) }

    private fun open(block: ChatMessage.Block, sheet: () -> ChatSheet) {
        state.update {
            val held = it.block(block.id)?.body is BlockBody.Answer
            if (held) it.copy(sheet = sheet()) else it
        }
    }
}
