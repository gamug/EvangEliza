package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.reference.ParsedReference
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.ReferenceMatch
import io.github.gamug.evangeliza.domain.search.ResolveReference

private const val MAX_RUN_WORDS = 6

/**
 * Domain layer (WI-029): the verses of the references the Reader wrote in the question, such as "Juan 3:16", read from
 * the version [invoke] is given. Neither search finds a verse by its reference, so the question is split into words and
 * runs of up to [MAX_RUN_WORDS] consecutive words that contain a digit are tried through [ResolveReference], longest
 * first at each start and left to right, without the punctuation around the run. When a run is a passage of the
 * version, its words are used up, so "1 Juan 4:7" is not also read as "Juan 4:7". A book the version lacks, a chapter
 * or verse out of range, and anything that is not a reference are skipped. The verses come in the order they appear in
 * the question, each once, at most [RetrievalLimits.MAX_NAMED_VERSES]; a longer passage keeps its first verses and
 * the scan stops there. Only the Reader's question is read, never the answer, and nothing is logged, because the
 * question is the Reader's text. A read that fails gives no verses for that run. Never throws, except for
 * cancellation. A chapter is read once per call, however many references name it. The reads and the book list of
 * [ResolveReference] go to storage, so the caller must call it off the main thread.
 */
class QuestionReferences(
    private val resolve: ResolveReference,
    private val reading: ReadingRepository
) {
    suspend operator fun invoke(question: String, versionCode: String): List<VerseId> {
        val words = question.split(SEPARATORS).filter { it.isNotEmpty() }
        val found = LinkedHashSet<VerseId>()
        val chapters = HashMap<ChapterRef, List<Verse>>()
        var start = 0
        while (start < words.size && found.size < RetrievalLimits.MAX_NAMED_VERSES) {
            val used = tryRunsAt(words, start, versionCode, found, chapters)
            start += used
        }
        return found.toList()
    }

    /** Adds the verses of the longest run at [start] that is a passage to [found]; the words it used, at least 1. */
    private suspend fun tryRunsAt(
        words: List<String>,
        start: Int,
        versionCode: String,
        found: MutableSet<VerseId>,
        chapters: MutableMap<ChapterRef, List<Verse>>
    ): Int {
        val longest = minOf(MAX_RUN_WORDS, words.size - start)
        for (length in longest downTo 1) {
            val candidate = words.subList(start, start + length).joinToString(" ").trimEdges()
            if (candidate.none { it.isDigit() }) continue
            val match = resolve(candidate, versionCode)
            if (match is ReferenceMatch.Passage) {
                addVerses(match, found, chapters)
                return length
            }
        }
        return 1
    }

    private suspend fun addVerses(
        match: ReferenceMatch.Passage,
        found: MutableSet<VerseId>,
        chapters: MutableMap<ChapterRef, List<Verse>>
    ) {
        val ref = match.ref
        val lastChapter = ref.chapterEnd ?: ref.chapter
        for (chapter in ref.chapter..lastChapter) {
            if (found.size >= RetrievalLimits.MAX_NAMED_VERSES) return
            val verses = chapters.getOrPut(ChapterRef(ref.book, chapter)) {
                readChapter(match.versionCode, ChapterRef(ref.book, chapter))
            }
            for (verse in verses) {
                if (found.size >= RetrievalLimits.MAX_NAMED_VERSES) return
                if (inRange(ref, chapter, lastChapter, verse.id.verse)) found.add(verse.id)
            }
        }
    }

    /** The verses of [ref] in the version, or none when the read fails. */
    private suspend fun readChapter(versionCode: String, ref: ChapterRef): List<Verse> = try {
        reading.verses(versionCode, ref)
    } catch (ignored: DomainException) {
        // This run gives no verses; the other references of the question still can.
        emptyList()
    }

    /** True when [verse] of [chapter] is inside [ref], whose last chapter is [lastChapter]. */
    private fun inRange(ref: ParsedReference, chapter: Int, lastChapter: Int, verse: Int): Boolean {
        val first = if (chapter == ref.chapter) ref.verseStart ?: 1 else 1
        val last = if (chapter == lastChapter) lastVerse(ref) else Int.MAX_VALUE
        return verse in first..last
    }

    /** The last verse of the last chapter: the one written after the dash, the lone verse, or the whole chapter. */
    private fun lastVerse(ref: ParsedReference): Int = ref.verseEnd
        ?: if (ref.verseStart != null && ref.chapterEnd == null) ref.verseStart!! else Int.MAX_VALUE

    /** Removes what is not a letter or a digit from both ends, so "¿Juan 3:16?" gives "Juan 3:16". */
    private fun String.trimEdges(): String = trim { !it.isLetterOrDigit() }
}

// Java's \s is ASCII only; non-breaking, zero-width and other Unicode spaces separate words too.
private val SEPARATORS = Regex("[\\s\\p{Zs}\\u200B\\uFEFF]+")
