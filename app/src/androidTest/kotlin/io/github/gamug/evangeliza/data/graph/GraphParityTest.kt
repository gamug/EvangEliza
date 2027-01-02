package io.github.gamug.evangeliza.data.graph

import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.domain.graph.GraphPredicate
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * TASK-136 parity: replays the 136 calls that TASK-178 recorded from P's store on the invented fixture graph
 * (`graph.sqlite`, schema 1.0, release `graph-parity`) and compares the ids, the order and the counts. The records
 * and the fixture are copies of `app/src/test/resources/graph-parity` (`GraphParityCopiesTest` keeps them equal).
 * Run it only on the emulator on port 5580.
 *
 * Skipped, because the typed API cannot ask for it (each is counted and listed in [EXPECTED_SKIPS]):
 * - #8 `claims_for` with `predicate=None`: P returns the name-match claims, which the graph keeps in `name_match`.
 * No other recorded call is skipped. Two cases are made expressible on purpose, as P reads them:
 * - #73 `find_labels` with `text=None`: P searches for `str(None)`, so the text is "None".
 * - #89 and #100 with an ordinal below `-2**63`: P clamps it to 64 bits, so it is `Long.MIN_VALUE`.
 * A limit that is not an `Int` or an ordinal that is not an integer would be skipped with its own reason
 * (`LIMIT_NOT_AN_INT`, `ORDINAL_NOT_A_LONG`); no recorded call has one.
 *
 * Compared after leaving out what the graph does not keep ([EXPECTED_DROPPED], rows of P's result):
 * - #5 `neighbours` of a passage with `crossReference`: the `crossReference` edge is dropped, its claims stay.
 * - #16, #17 and #22: the claims of Nave's wrong references and the sibling claim, which have no id. The limits
 *   of these calls (500, 500, 50) are far above their row counts, so no dropped row can change which rows are cut.
 * - #103 `source`: P says "CC BY" for a source whose licence words were approved in TASK-134 (adr-026).
 * The claim IRI, the marker, the descent kind, the kind and the name-match columns are not compared: not kept.
 */
@RunWith(AndroidJUnit4::class)
class GraphParityTest {
    private lateinit var fixtureFile: File
    private lateinit var fixture: SQLiteDatabase
    private lateinit var store: SqliteGraphStore
    private lateinit var document: ParityDocument
    private lateinit var ids: ParityIds

    @Before
    fun openTheFixtureAndTheRecords() {
        val folder =
            File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, RELEASE)
        folder.mkdirs()
        fixtureFile = File(folder, "graph.sqlite")
        val resource = "graph-parity/graph.sqlite"
        val source =
            checkNotNull(javaClass.classLoader?.getResourceAsStream(resource)) {
                "Missing $resource"
            }
        source.use { input -> fixtureFile.outputStream().use { input.copyTo(it) } }
        store = SqliteGraphStore.open(fixtureFile)
        fixture = SQLiteDatabase.openDatabase(fixtureFile.path, null, SQLiteDatabase.OPEN_READONLY)
        document = ParityDocument.load()
        ids = ParityIds(document.baseIri, document.claimOrder, fixture)
    }

    @After
    fun closeEverything() {
        fixture.close()
        store.close()
        fixtureFile.delete()
    }

    private fun scalar(sql: String): String = fixture.rawQuery(sql, null).use {
        it.moveToFirst()
        it.getString(0)
    }

    @Test
    fun theSqliteOfThisPhoneIsRecordedAndIsNotOlderThanTheOneThatAdr026Believes() {
        val version = scalar("SELECT sqlite_version()")
        Log.i(TAG, "sqlite_version=$version api=${android.os.Build.VERSION.SDK_INT}")
        val numbers = version.split(".").map { it.toInt() }

        assertTrue(
            "SQLite $version is older than 3.18",
            numbers[0] > 3 || (numbers[0] == 3 && numbers[1] >= MIN_MINOR)
        )
    }

    @Test
    fun theFixtureIsTheGraphThatTheRecordsTalkAbout() {
        assertEquals("graph-parity", scalar("SELECT value FROM meta WHERE key = 'release'"))
        assertEquals(document.baseIri, scalar("SELECT value FROM meta WHERE key = 'base_iri'"))
        assertEquals(
            scalar("SELECT value FROM meta WHERE key = 'rows.claim'").toInt(),
            document.claimOrder.size
        )
        val rows = scalar("SELECT value FROM meta WHERE key = 'rows.node'").toInt() +
            scalar("SELECT value FROM meta WHERE key = 'rows.passage'").toInt()
        assertEquals(rows, ids.size())
        assertEquals(EXPECTED_CALLS, document.cases.size)
    }

    @Test
    fun theCodesOfThePredicatesFollowTheAlphabeticalOrderOfTheirNames() {
        val names = GraphPredicate.entries.map { it.name.replaceFirstChar(Char::lowercase) }

        assertEquals(names.sorted(), names)
        assertEquals((1..names.size).toList(), GraphPredicate.entries.map { it.code })
    }

    @Test
    fun everyRecordedCallGivesTheSameIdsInTheSameOrderAsP() {
        val runner = ParityRunner(store, ids)
        val report = runner.replay(document.cases)

        assertEquals(
            "differences: ${report.failures.take(MAX_FAILURES_SHOWN)}",
            emptyList<String>(),
            report.failures
        )
        assertEquals(
            "the methods of P's store",
            document.cases.map {
                it.method
            }.toSet(),
            runner.methods()
        )
        assertEquals(EXPECTED_METHODS, runner.methods().size)
        assertEquals(EXPECTED_SKIPS, report.skipped)
        assertEquals(EXPECTED_DROPPED, report.dropped)
        assertEquals(EXPECTED_REWORDED, report.reworded)
        assertEquals(EXPECTED_CALLS - EXPECTED_SKIPS.size, report.compared.size)
        assertEquals(
            document.cases.count { it.index !in EXPECTED_SKIPS },
            report.compared.size
        )
    }

    private companion object {
        const val TAG = "GraphParityTest"
        const val RELEASE = "graph-parity"
        const val MIN_MINOR = 18
        const val EXPECTED_CALLS = 136
        const val EXPECTED_METHODS = 20
        const val MAX_FAILURES_SHOWN = 10

        val EXPECTED_SKIPS =
            mapOf(
                8 to SkipReason.NAME_MATCH_CLAIMS
            )

        val EXPECTED_DROPPED = mapOf(5 to 1, 16 to 2, 17 to 1, 22 to 1)
        val EXPECTED_REWORDED = mapOf(103 to 1)
    }
}
