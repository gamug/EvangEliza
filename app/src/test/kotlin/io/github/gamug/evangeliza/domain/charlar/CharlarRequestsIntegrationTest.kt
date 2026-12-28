package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private const val VERSION = "rvg_2004"
private const val VERSES = 10

/** Test helper: two chapters of ten verses each, with the text "c<chapter>v<verse>". */
private class TwoChapters : ReadingRepository {
    override suspend fun verses(versionCode: String, ref: ChapterRef): List<Verse> =
        if (ref.book == 1 && ref.chapter in 1..2) {
            (1..VERSES).map { Verse(VerseId(1, ref.chapter, it), "c${ref.chapter}v$it") }
        } else {
            emptyList()
        }

    override suspend fun versions(): List<VersionInfo> = emptyList()

    override suspend fun books(versionCode: String): List<BookInfo> = emptyList()

    override suspend fun verseCount(versionCode: String, ref: ChapterRef): Int = 0

    override suspend fun verseTexts(
        versionCode: String,
        ids: Collection<VerseId>
    ): Map<VerseId, String> = emptyMap()
}

class CharlarRequestsIntegrationTest {
    @Test
    fun realBuildPassagesOutputBecomesTheExactRequest() = runTest {
        val sent = BuildPassages(TwoChapters()).invoke(
            VERSION,
            ranked = listOf(VerseId(1, 1, 6), VerseId(1, 2, 3), VerseId(1, 1, 9)),
            named = listOf(VerseId(1, 1, 5))
        )

        val request = CharlarRequests.synthesis("¿Qué es la fe?", sent)

        val chapterOne = (4..10).joinToString("\n") { "[v:1-1-$it] c1v$it" }
        val chapterTwo = (1..5).joinToString("\n") { "[v:1-2-$it] c2v$it" }
        val block = "$chapterOne\n\n$chapterTwo"
        assertEquals("Pregunta:\n¿Qué es la fe?\n\nVersículos:\n$block", request.content)
        val counted = sent.verses.sumOf { PassageSizing.lineLength(it.id, it.text) }
        assertEquals(counted - 1 + 1, block.length)
    }
}
