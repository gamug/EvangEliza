package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.ExactTextRepository

/** Test helper: finds the verses holding every word by scanning a fake reading repository, in Bible order. */
class ScanningExactText(private val reading: ReadingRepository) : ExactTextRepository {
    override suspend fun findVerses(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): List<Verse> {
        val found = mutableListOf<Verse>()
        for (book in reading.books(versionCode)) {
            for (chapter in 1..book.chapterCount) {
                reading.verses(versionCode, ChapterRef(book.number, chapter))
                    .filterTo(found) { verse -> holdsAll(verse.text, words) }
            }
        }
        return found.take(limit)
    }

    private fun holdsAll(text: String, words: List<String>): Boolean {
        val held = TextNormalizer.normalize(text).split(' ').toSet()
        return words.all { it in held }
    }
}
