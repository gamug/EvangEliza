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
 * the scan stops there. After a reference with a verse and a comma, a word that is only a number or a range ("18",
 * "18-19") names more verses of the last chapter of that reference (TASK-192), when it is higher than the verse
 * before it, exists in the chapter, and no run starting at that word names a book ("2 Corintios 5:17"); a chain of
 * groups ends at the first word that is not one, and another chapter after a comma is not read. Only the Reader's
 * question is read, never the answer, and nothing is logged, because the question is the Reader's text. A read that
 * fails gives no verses for that run. Never throws, except for cancellation. A chapter is read once per call, however
 * many references or groups name it. The reads and the book list of [ResolveReference] go to storage, so the caller
 * must call it off the main thread.
 */
class QuestionReferences(
    private val resolve: ResolveReference,
    private val reading: ReadingRepository
) {
    suspend operator fun invoke(question: String, versionCode: String): List<VerseId> {
        val words = question.replace(TIGHT_LIST) { it.value.replace(",", ", ") }
            .split(SEPARATORS).filter { it.isNotEmpty() }
        val scan = Scan(versionCode)
        var start = 0
        while (start < words.size && scan.found.size < RetrievalLimits.MAX_NAMED_VERSES) {
            start += wordsUsedAt(words, start, scan)
        }
        return scan.found.toList()
    }

    /** Adds the verses of what starts at [start] to [scan]; the words it used, at least 1. */
    private suspend fun wordsUsedAt(words: List<String>, start: Int, scan: Scan): Int {
        val before = scan.open
        scan.open = null
        var namesABook = false
        val longest = minOf(MAX_RUN_WORDS, words.size - start)
        for (length in longest downTo 1) {
            val run = words.subList(start, start + length)
            val candidate = run.joinToString(" ").trimEdges()
            if (candidate.none { it.isDigit() }) continue
            val match = resolve(candidate, scan.versionCode)
            if (match is ReferenceMatch.Passage) {
                addPassage(match.ref, run.last(), scan)
                return length
            }
            if (match != ReferenceMatch.NotAReference) namesABook = true
        }
        if (before != null && !namesABook) {
            groupAfter(before, words[start], scan)?.let { addPassage(it, words[start], scan) }
        }
        return 1
    }

    /** Adds the verses of [ref]; when [lastWord] ends with a comma, the next word may be another group. */
    private suspend fun addPassage(ref: ParsedReference, lastWord: String, scan: Scan) {
        addVerses(ref, scan)
        if (ref.verseStart != null && lastWord.endsWith(',')) scan.open = ref
    }

    /** [word] read as more verses of the last chapter of [before], or null when it is not that. */
    private suspend fun groupAfter(
        before: ParsedReference,
        word: String,
        scan: Scan
    ): ParsedReference? {
        val numbers = GROUP.matchEntire(word)?.groupValues ?: return null
        val first = numbers[1].toInt()
        val end = numbers[2].toIntOrNull()
        val chapter = before.chapterEnd ?: before.chapter
        val ascending = first > lastVerse(before) && (end == null || end > first)
        val lastInChapter =
            versesOf(ChapterRef(before.book, chapter), scan).lastOrNull()?.id?.verse ?: 0
        val fits = ascending && (end ?: first) <= lastInChapter
        return if (fits) ParsedReference(before.book, chapter, first, null, end) else null
    }

    private suspend fun addVerses(ref: ParsedReference, scan: Scan) {
        val lastChapter = ref.chapterEnd ?: ref.chapter
        for (chapter in ref.chapter..lastChapter) {
            if (scan.found.size >= RetrievalLimits.MAX_NAMED_VERSES) return
            val verses = versesOf(ChapterRef(ref.book, chapter), scan)
            for (verse in verses) {
                if (scan.found.size >= RetrievalLimits.MAX_NAMED_VERSES) return
                if (inRange(ref, chapter, lastChapter, verse.id.verse)) scan.found.add(verse.id)
            }
        }
    }

    private suspend fun versesOf(ref: ChapterRef, scan: Scan): List<Verse> =
        scan.chapters.getOrPut(ref) { readChapter(scan.versionCode, ref) }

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

/** What one call has read so far. [open] is the reference a comma followed, so a lone verse group may continue it. */
private class Scan(val versionCode: String) {
    val found = LinkedHashSet<VerseId>()
    val chapters = HashMap<ChapterRef, List<Verse>>()
    var open: ParsedReference? = null
}

// One number or range ("18", "18-19") with only punctuation after it, such as "18)" or "19?".
private val GROUP = Regex("""(\d{1,3})(?:[-–—](\d{1,3}))?[^\p{L}\p{N}]*""")

// A list of verses without spaces after the commas, such as ":16,18-19", gets the spaces.
private val TIGHT_LIST =
    Regex("""[:.]\d{1,3}(?:[-–—]\d{1,3})?(?:,\d{1,3}(?:[-–—]\d{1,3})?)+""")

// Java's \s is ASCII only; non-breaking, zero-width and other Unicode spaces separate words too.
private val SEPARATORS = Regex("[\\s\\p{Zs}\\u200B\\uFEFF]+")
