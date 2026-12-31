package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.text.TextNormalizer

/** Domain layer: the distinct normalised words of a query, in the order they are written (FR-038). */
object QueryWords {
    fun of(query: String): List<String> =
        TextNormalizer.normalize(query).split(' ').filter { it.isNotEmpty() }.distinct()
}
