package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreprocessingExperimentRunnerTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val tokenizer = FakeTokenizer()
    private val session = FakeEncoderSession()
    private val logs = ArrayList<String>()
    private var csvHash = "hash-1"
    private var rows: List<BibleCsvRow> = Excerpt.rows()

    private val queries =
        listOf(
            evalQuery("agua viva", vid(1, 1, 1), line = 1),
            evalQuery("luz clara", vid(2, 1, 1), line = 2),
            evalQuery("sin respuesta", vid(9, 9, 9), line = 3)
        )

    private fun environment() = ExperimentEnvironment(
        { rows },
        { csvHash },
        tokenizer::encode,
        SequenceEmbedder(session),
        EmbeddingCache(File(folder.root, "cache"))
    )

    private fun runner() =
        PreprocessingExperimentRunner(environment(), queries, EvalSettings(), logs::add)

    private val three =
        listOf(
            PreprocessingVariant.V1,
            PreprocessingVariant.V1_FLOAT,
            PreprocessingVariant.QUERY_AS_PASSAGE
        )

    @Test
    fun variantsOfOneFormatEmbedThePassagesOnce() {
        runner().run(three, listOf("rv_1858"))
        assertEquals(Excerpt.ROWS + 2 * three.size, session.runs)
        val passageInputs = tokenizer.seen.count { it.startsWith("passage: ") }
        assertEquals(Excerpt.ROWS + 2, passageInputs)
    }

    @Test
    fun aSecondRunWithTheSameCacheEmbedsOnlyTheQueries() {
        runner().run(three, listOf("rv_1858"))
        val before = session.runs
        logs.clear()
        runner().run(three, listOf("rv_1858"))
        assertEquals(2 * three.size, session.runs - before)
        assertEquals(listOf("rv_1858 raw: cached"), logs)
    }

    @Test
    fun aChangedCsvHashEmbedsThePassagesAgain() {
        runner().run(three, listOf("rv_1858"))
        val before = session.runs
        csvHash = "hash-2"
        runner().run(three, listOf("rv_1858"))
        assertEquals(Excerpt.ROWS + 2 * three.size, session.runs - before)
    }

    @Test
    fun aCachedEntryWithAnotherRowCountIsEmbeddedAgain() {
        val key =
            EmbeddingKey(
                PassageFormat.RAW,
                "rv_1858",
                csvHash,
                PinnedIndexIdentity.V1.modelSha256
            )
        val dimension = PinnedEncoder.DIMENSION
        EmbeddingCache(File(folder.root, "cache"))
            .store(key, EmbeddedPassages(1, dimension, FloatArray(dimension)))
        runner().run(listOf(PreprocessingVariant.V1), listOf("rv_1858"))
        assertEquals(Excerpt.ROWS + 2, session.runs)
    }

    @Test
    fun eachVariantEmbedsItsQueriesWithItsPrefix() {
        runner().run(three, listOf("rv_1858"))
        assertTrue("query: agua viva" in tokenizer.seen)
        assertTrue("passage: agua viva" in tokenizer.seen)
        assertEquals(2, tokenizer.seen.count { it == "query: agua viva" })
    }

    @Test
    fun resultsFollowTheRequestedOrders() {
        val results =
            runner().run(
                listOf(PreprocessingVariant.V1_FLOAT, PreprocessingVariant.V1),
                listOf("rv_1909", "rv_1858")
            )
        assertEquals(
            listOf(PreprocessingVariant.V1_FLOAT, PreprocessingVariant.V1),
            results.map { it.variant }
        )
        for (result in results) {
            assertEquals(listOf("rv_1909", "rv_1858"), result.results.map { it.version })
        }
    }

    @Test
    fun aQueryWithoutAnExpectedIdInTheVersionIsNotScored() {
        val result = runner().run(listOf(PreprocessingVariant.V1), listOf("rv_1858")).single()
        val version = result.results.single()
        assertEquals(listOf(3), version.unscored.map { it.line })
        assertEquals(2, version.mode(EvalMode.SEMANTIC).scored)
    }

    @Test
    fun progressIsLoggedEveryTwoThousandRows() {
        rows =
            (1..PROGRESS_ROWS).map { BibleCsvRow(it, "Libro", vid(1, 1, it), "palabra $it") }
        runner().run(listOf(PreprocessingVariant.V1), listOf("rv_1858"))
        assertEquals(listOf("rv_1858 raw: 2000 of 2000 rows"), logs)
    }

    private companion object {
        const val PROGRESS_ROWS = 2000
    }
}
