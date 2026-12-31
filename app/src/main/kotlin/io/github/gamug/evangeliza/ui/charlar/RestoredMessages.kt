package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.chats.RestoredChat

/**
 * The messages of a saved chat as the log shows them: each question at its saved position, and its reply, if it has
 * one that shows something, at the position of the reply labelled with the version it was written for. A reply never
 * runs again, so no block waits.
 */
internal fun RestoredChat.toMessages(): List<ChatMessage> = exchanges.flatMap { exchange ->
    val query = ChatMessage.Query(exchange.position, exchange.text, exchange.mode)
    val block = exchange.reply?.let { reply ->
        reply.answer.toBody()?.let { body ->
            ChatMessage.Block(
                reply.position,
                query.id,
                reply.version.code,
                reply.version.name,
                body
            )
        }
    }
    listOfNotNull(query, block)
}
