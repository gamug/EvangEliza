package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse

/**
 * Domain layer: the size and window arithmetic of [BuildPassages], free of any read so it can be tested alone.
 */
internal object PassageSizing {
    /** The characters of one line of the tagged block: tag, a space, the text and a line break. */
    fun lineLength(id: VerseId, text: String): Int = VerseTag.of(id).length + 1 + text.length + 1

    /**
     * The numbers of [verse] and of the [context] verses before and after it that the chapter holds
     * ([available]), in order. The offsets are by verse number, so a gap in the numbering shortens the window.
     */
    fun window(verse: Int, context: Int, available: Set<Int>): List<Int> =
        ((verse - context)..(verse + context)).filter { it in available }

    /** True when [added] more characters keep a block of [used] characters within [max]. */
    fun fits(used: Int, added: Int, max: Int): Boolean = used + added <= max
}

/**
 * Domain layer (WI-029): the verses sent to a provider, built from the verses found. Verses are taken in rank order,
 * at most [RetrievalLimits.MAX_PASSAGES] of them (a verse the version does not hold takes no place); each brings
 * [RetrievalLimits.CONTEXT_VERSES] neighbours before and after, from its own chapter, and overlaps are stored once.
 * Verses named in the question go first, at most [RetrievalLimits.MAX_NAMED_VERSES], without context. Adding stops
 * before the first window that would take the tagged block past [RetrievalLimits.MAX_CHARACTERS], counting each line
 * as in [PassageSizing.lineLength]; the blank lines the request builder puts between separate passages are not counted.
 * The text comes only from the version [versionCode] through the reading repository; a version without the book, or
 * a chapter that cannot be read, gives no verses. The result is in Bible order. Never throws, except for cancellation.
 */
class BuildPassages(private val reading: ReadingRepository) {
    suspend operator fun invoke(
        versionCode: String,
        ranked: List<VerseId>,
        named: List<VerseId> = emptyList()
    ): SentVerses {
        val chapters = ChapterCache(reading, versionCode)
        val block = Block()
        val fitted = fill(block, chapters, named.distinct(), 0, RetrievalLimits.MAX_NAMED_VERSES)
        if (fitted) {
            fill(
                block,
                chapters,
                ranked.distinct(),
                RetrievalLimits.CONTEXT_VERSES,
                RetrievalLimits.MAX_PASSAGES
            )
        }
        return SentVerses(versionCode, block.verses())
    }

    /**
     * Adds the window of each of [ids] until [maxCount] verses the version holds were taken. False when a window
     * would pass the character limit, so adding must stop altogether.
     */
    private suspend fun fill(
        block: Block,
        chapters: ChapterCache,
        ids: List<VerseId>,
        context: Int,
        maxCount: Int
    ): Boolean {
        var count = 0
        var fitted = true
        val pending = ids.iterator()
        while (fitted && count < maxCount && pending.hasNext()) {
            val window = chapters.window(pending.next(), context)
            if (window.isNotEmpty()) {
                fitted = block.add(window)
                count++
            }
        }
        return fitted
    }

    /** The chapters read so far; a chapter that cannot be read counts as empty. */
    private class ChapterCache(
        private val reading: ReadingRepository,
        private val versionCode: String
    ) {
        private val byChapter = HashMap<ChapterRef, Map<Int, Verse>>()

        /** The verses around [id], or none when the verse itself is not held. */
        suspend fun window(id: VerseId, context: Int): List<Verse> {
            val chapter = chapterOf(id)
            if (id.verse !in chapter) return emptyList()
            return PassageSizing.window(id.verse, context, chapter.keys).map {
                chapter.getValue(it)
            }
        }

        private suspend fun chapterOf(id: VerseId): Map<Int, Verse> {
            val ref = ChapterRef(id.book, id.chapter)
            byChapter[ref]?.let { return it }
            val read = try {
                reading.verses(versionCode, ref).associateBy { it.id.verse }
            } catch (ignored: DomainException) {
                // The chapter gives no verses; the others still can.
                emptyMap()
            }
            byChapter[ref] = read
            return read
        }
    }

    /** The verses held so far and the characters of their tagged lines. */
    private class Block {
        private val held = HashMap<VerseId, Verse>()
        private var characters = 0

        /** Adds the verses of [window] not held yet; false, adding nothing, when they would pass the limit. */
        fun add(window: List<Verse>): Boolean {
            val fresh = window.filter { it.id !in held }
            val added = fresh.sumOf { PassageSizing.lineLength(it.id, it.text) }
            if (!PassageSizing.fits(characters, added, RetrievalLimits.MAX_CHARACTERS)) return false
            fresh.forEach { held[it.id] = it }
            characters += added
            return true
        }

        fun verses(): List<Verse> = held.values.sortedBy { it.id }
    }
}
