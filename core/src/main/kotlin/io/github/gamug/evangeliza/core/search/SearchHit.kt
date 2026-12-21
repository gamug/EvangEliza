package io.github.gamug.evangeliza.core.search

/** One search result: the vector [index] and its approximate cosine [score]. */
data class SearchHit(val index: Int, val score: Float)
