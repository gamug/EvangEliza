package io.github.gamug.evangeliza.core.tokenizer

/** Prefix that multilingual-e5 expects before a search query. */
const val QUERY_PREFIX = "query: "

/** Prefix that multilingual-e5 expects before an indexed passage, such as a verse. */
const val PASSAGE_PREFIX = "passage: "

/** Returns [text] as a multilingual-e5 query input. */
fun queryInput(text: String): String = QUERY_PREFIX + text

/** Returns [text] as a multilingual-e5 passage input. */
fun passageInput(text: String): String = PASSAGE_PREFIX + text
