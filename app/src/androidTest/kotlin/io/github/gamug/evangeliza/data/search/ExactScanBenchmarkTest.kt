package io.github.gamug.evangeliza.data.search

import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.data.db.BibleDao
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.entities.VerseEntity
import io.github.gamug.evangeliza.domain.search.ExactSearchResult
import io.github.gamug.evangeliza.domain.search.SearchExactText
import io.github.gamug.evangeliza.spike.formatMs
import io.github.gamug.evangeliza.spike.summary
import io.github.gamug.evangeliza.spike.timed
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * TASK-078: latency of the exact-text scan, and of an FTS4 alternative, on invented text in a throwaway database.
 * Skipped unless `-e exactScan true`. It fails on a wrong precondition or a wrong result, never on latency. See
 * docs/ENVIRONMENT.md, section "Exact-text scan benchmark (TASK-078)". It logs numbers only, never text.
 */
@RunWith(AndroidJUnit4::class)
class ExactScanBenchmarkTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val enabled = InstrumentationRegistry.getArguments().getString("exactScan") == "true"

    @Test
    fun measuresExactScanAndFts() {
        assumeTrue("exactScan is not true; benchmark skipped", enabled)
        context.deleteDatabase(DATABASE_NAME)
        try {
            val corpus = SyntheticCorpus(SEED)
            val queries = corpus.queries()
            checkQueriesAreNormalized(queries)
            val counts = populate(corpus, queries)
            put("fullScanVerses", VERSIONS.first { it.code == QUERY_VERSION }.rows)
            runScan(queries, counts)
            runFts(queries, counts)
        } finally {
            context.deleteDatabase(DATABASE_NAME)
        }
    }

    private fun checkQueriesAreNormalized(queries: List<BenchQuery>) {
        for (query in queries) {
            assertEquals(
                query.label,
                query.words,
                TextNormalizer.normalize(query.words.joinToString(" ")).split(' ')
            )
        }
    }

    /** Fills the database and returns, for each query, how many verses of the query version hold all its words. */
    private fun populate(corpus: SyntheticCorpus, queries: List<BenchQuery>): IntArray {
        val counts = IntArray(queries.size)
        val database = openDatabase()
        try {
            for (spec in VERSIONS) store(database.bibleDao(), corpus, spec, queries, counts)
        } finally {
            database.close()
        }
        queries.forEachIndexed { i, q -> put("${q.label}.expectedRows", counts[i]) }
        return counts
    }

    private fun store(
        dao: BibleDao,
        corpus: SyntheticCorpus,
        spec: VersionSpec,
        queries: List<BenchQuery>,
        counts: IntArray
    ) {
        runBlocking { dao.insertVersion(corpus.versionEntity(spec)) }
        corpus.verses(spec).chunked(INSERT_CHUNK).forEach { chunk ->
            runBlocking { dao.insertVerses(chunk) }
            if (spec.code == QUERY_VERSION) count(chunk, queries, counts)
        }
        assertEquals(spec.rows, runBlocking { dao.countVerses(spec.code) })
    }

    private fun count(chunk: List<VerseEntity>, queries: List<BenchQuery>, counts: IntArray) {
        for (verse in chunk) {
            val words = verse.normalizedText.split(' ').toSet()
            queries.forEachIndexed { i, q -> if (words.containsAll(q.words)) counts[i]++ }
        }
    }

    private fun runScan(queries: List<BenchQuery>, counts: IntArray) {
        val database = openDatabase()
        try {
            val repository = RoomExactTextRepository(database)
            val search = SearchExactText(repository)
            queries.forEachIndexed { i, q ->
                val query = q.words.joinToString(" ")
                val call = { runBlocking { search(QUERY_VERSION, query, LIMIT) } }
                if (i == 0) {
                    val cold = timed(call)
                    put("cold.${q.label}.scan.ms", formatMs(cold.ns / NS_PER_MS))
                    checkResult(cold.value, counts[i])
                }
                val last = arrayOfNulls<ExactSearchResult>(1)
                report("${q.label}.scan", measure { last[0] = call() })
                checkResult(requireNotNull(last[0]), counts[i])
                val rows = runBlocking {
                    repository.findVerses(QUERY_VERSION, q.words, LIMIT + 1)
                }.size
                assertEquals(q.label, minOf(counts[i], LIMIT + 1), rows)
            }
        } finally {
            database.close()
        }
    }

    private fun runFts(queries: List<BenchQuery>, counts: IntArray) {
        val file = context.getDatabasePath(DATABASE_NAME)
        val sizeBefore = file.length()
        val database = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            val fts = FtsProbe(database)
            val rebuild = timed { fts.build() }
            put("fts.rebuildMs", formatMs(rebuild.ns / NS_PER_MS))
            put("fts.dbBytesBefore", sizeBefore)
            put("fts.dbBytesAfter", file.length())
            fts.plan(LIMIT + 1).forEachIndexed { i, line -> put("fts.plan.$i", line) }
            queries.forEachIndexed { i, q ->
                val rows = IntArray(1)
                report(
                    "${q.label}.fts",
                    measure {
                        rows[0] =
                            fts.count(QUERY_VERSION, q.words, LIMIT + 1)
                    }
                )
                assertEquals(q.label, minOf(counts[i], LIMIT + 1), rows[0])
            }
        } finally {
            database.close()
        }
    }

    private fun checkResult(result: ExactSearchResult, count: Int) {
        assertEquals(minOf(count, LIMIT), result.matches.size)
        assertEquals(count > LIMIT, result.cutOff)
    }

    private fun measure(call: () -> Unit): LongArray {
        repeat(WARMUPS) { call() }
        return LongArray(TIMED) { timed(call).ns }
    }

    private fun report(prefix: String, ns: LongArray) {
        val s = summary(ns)
        put("$prefix.p50Ms", formatMs(s.p50))
        put("$prefix.p95Ms", formatMs(s.p95))
        put("$prefix.maxMs", formatMs(s.max))
        put("$prefix.meanMs", formatMs(s.mean))
        put("$prefix.n", s.n)
    }

    private fun openDatabase(): EvangelizaDatabase =
        Room.databaseBuilder(context, EvangelizaDatabase::class.java, DATABASE_NAME).build()

    private fun put(key: String, value: Any?) {
        Log.i(TAG, "$key=$value")
    }

    private companion object {
        const val TAG = "ExactScanBench"
        const val DATABASE_NAME = "exact-scan-benchmark.db"
        const val QUERY_VERSION = "syn1"
        const val SEED = 20261218L
        const val LIMIT = 15
        const val WARMUPS = 5
        const val TIMED = 50
        const val INSERT_CHUNK = 1_000
        const val NS_PER_MS = 1_000_000.0
        const val FULL_VERSE_COUNT = 31_102
        const val SHORT_VERSE_COUNT = 7_957
        val VERSIONS = listOf(
            VersionSpec(QUERY_VERSION, FULL_VERSE_COUNT),
            VersionSpec("syn2", FULL_VERSE_COUNT),
            VersionSpec("syn3", SHORT_VERSE_COUNT)
        )
    }
}
