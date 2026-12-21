package io.github.gamug.evangeliza.data.search

import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.data.db.entities.VerseEntity
import java.util.Random
import kotlin.math.pow

/** One invented version of the benchmark database. */
internal class VersionSpec(val code: String, val rows: Int)

/** One query class of the benchmark: [words] are already normalized. */
internal class BenchQuery(val label: String, val words: List<String>)

/**
 * Invented text for the exact-scan benchmark: a vocabulary of invented word types picked in a Zipf-like way,
 * with a few planted words of known frequency. Nothing here is Bible text.
 */
internal class SyntheticCorpus(private val seed: Long) {
    private val vocabulary: List<Pair<String, String>> = buildVocabulary()

    /** The most frequent invented word, normalized. */
    val frequentWord: String get() = vocabulary.first().second

    fun queries(): List<BenchQuery> = listOf(
        BenchQuery("Q0", listOf(NEVER_A, NEVER_B)),
        BenchQuery("Q1", listOf(frequentWord)),
        BenchQuery("Q2", listOf(FIVE_A, FIVE_B)),
        BenchQuery("Q3", listOf(FIVE_A, FIVE_B, HUNDREDS, frequentWord))
    )

    fun versionEntity(spec: VersionSpec) = BibleVersionEntity(
        code = spec.code,
        name = "Versión sintética",
        coverage = "full",
        licenseNote = "Texto inventado",
        normalizationVersion = TextNormalizer.NORMALIZATION_VERSION,
        verseCount = spec.rows,
        sourceSha256 = "00",
        importedAt = 0L
    )

    /** The verses of [spec] in Bible order. The same seed always gives the same verses. */
    fun verses(spec: VersionSpec): Sequence<VerseEntity> {
        val random = Random(seed + spec.code.hashCode())
        val perBook = (spec.rows + BOOKS - 1) / BOOKS
        return (0 until spec.rows).asSequence().map { index ->
            val inBook = index % perBook
            val book = 1 + index / perBook
            val chapter = 1 + inBook / VERSES_PER_CHAPTER
            val verse = 1 + inBook % VERSES_PER_CHAPTER
            val text = textOf(index, random)
            VerseEntity(
                versionCode = spec.code,
                book = book,
                chapter = chapter,
                verse = verse,
                verseId = "$book-$chapter-$verse",
                text = text,
                normalizedText = TextNormalizer.normalize(text)
            )
        }
    }

    private fun textOf(index: Int, random: Random): String {
        val count = MIN_WORDS + random.nextInt(MAX_WORDS - MIN_WORDS + 1)
        val words = ArrayList<String>(count + PLANTED_MAX)
        repeat(count) {
            val rank = (vocabulary.size.toDouble().pow(random.nextDouble()).toInt() - 1)
                .coerceIn(0, vocabulary.lastIndex)
            words.add(vocabulary[rank].first)
        }
        if (index % FIVE_STEP == FIVE_OFFSET &&
            index / FIVE_STEP < FIVE_TIMES
        ) {
            words.addAll(listOf(FIVE_A, FIVE_B))
        }
        if (index % HUNDREDS_STEP == 0) words.add(HUNDREDS)
        return words.joinToString(" ").replaceFirstChar { it.uppercaseChar() } + "."
    }

    private fun buildVocabulary(): List<Pair<String, String>> {
        val random = Random(seed)
        val seen = LinkedHashSet<String>()
        val result = ArrayList<Pair<String, String>>(VOCABULARY_SIZE)
        while (result.size < VOCABULARY_SIZE) {
            val word = StringBuilder()
            repeat(MIN_SYLLABLES + random.nextInt(MAX_SYLLABLES - MIN_SYLLABLES + 1)) {
                word.append(CONSONANTS[random.nextInt(CONSONANTS.length)])
                word.append(VOWELS[random.nextInt(VOWELS.length)])
            }
            val plain = word.toString()
            if (!seen.add(plain)) continue
            val shown = if (random.nextInt(ACCENT_ONE_IN) == 0) accented(plain) else plain
            result.add(shown to TextNormalizer.normalize(shown))
        }
        return result
    }

    private fun accented(word: String): String {
        val at = word.indexOfLast { it in VOWELS }
        return word.substring(0, at) + ACCENTED.getValue(word[at]) + word.substring(at + 1)
    }

    companion object {
        const val BOOKS = 66
        const val VERSES_PER_CHAPTER = 30
        const val NEVER_A = "nuncaxa"
        const val NEVER_B = "jamasxo"
        const val FIVE_A = "marcacinco"
        const val FIVE_B = "marcaseis"
        const val HUNDREDS = "marcaciento"
        private const val CONSONANTS = "bcdfghjlmnñprstv"
        private const val VOWELS = "aeiou"
        private val ACCENTED = mapOf('a' to 'á', 'e' to 'é', 'i' to 'í', 'o' to 'ó', 'u' to 'ú')
        private const val VOCABULARY_SIZE = 12_000
        private const val MIN_SYLLABLES = 2
        private const val MAX_SYLLABLES = 4
        private const val ACCENT_ONE_IN = 8
        private const val MIN_WORDS = 5
        private const val MAX_WORDS = 60
        private const val PLANTED_MAX = 3
        private const val FIVE_STEP = 6_001
        private const val FIVE_OFFSET = 13
        private const val FIVE_TIMES = 5
        private const val HUNDREDS_STEP = 155
    }
}
