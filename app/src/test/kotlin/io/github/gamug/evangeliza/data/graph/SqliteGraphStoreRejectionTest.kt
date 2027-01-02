package io.github.gamug.evangeliza.data.graph

import android.database.sqlite.SQLiteDatabase
import io.github.gamug.evangeliza.domain.graph.GraphRejectedException
import io.github.gamug.evangeliza.domain.graph.GraphRejection
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** One test for each reason that adr-026 lists for `graph.sqlite`, in its order, and the order itself. */
@RunWith(RobolectricTestRunner::class)
class SqliteGraphStoreRejectionTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun graph() = InventedGraphFile(folder.root)

    private fun reasonOf(file: File): GraphRejection {
        try {
            SqliteGraphStore.open(file).close()
        } catch (rejected: GraphRejectedException) {
            return rejected.reason
        }
        fail("the file was not rejected")
        throw AssertionError()
    }

    @Test
    fun aValidFileOpensAndCloses() {
        SqliteGraphStore.open(graph().write()).close()
    }

    @Test
    fun aMissingFileIsCannotOpen() {
        assertEquals(
            GraphRejection.CANNOT_OPEN,
            reasonOf(File(folder.root, "release-one/graph.sqlite"))
        )
    }

    @Test
    fun aFileThatIsNotSqliteIsCannotOpen() {
        val file = File(folder.newFolder("release-one"), "graph.sqlite")
        file.writeBytes(ByteArray(JUNK_BYTES) { (it * 31 + 7).toByte() })

        assertEquals(GraphRejection.CANNOT_OPEN, reasonOf(file))
    }

    @Test
    fun aFolderInPlaceOfTheFileIsCannotOpen() {
        assertEquals(GraphRejection.CANNOT_OPEN, reasonOf(folder.newFolder("release-one")))
    }

    @Test
    fun aMetaTableWithoutItsColumnsIsCannotOpen() {
        val file =
            graph().apply {
                missingTables = setOf("meta")
                extraSql = listOf("CREATE TABLE meta (name TEXT)")
            }.write()

        assertEquals(GraphRejection.CANNOT_OPEN, reasonOf(file))
    }

    @Test
    fun aMissingSchemaVersionIsUnsupportedSchema() {
        val file = graph().apply { meta.remove("schema_version") }.write()

        assertEquals(GraphRejection.UNSUPPORTED_SCHEMA, reasonOf(file))
    }

    @Test
    fun noMetaTableMeansNoSchemaVersion() {
        val file = graph().apply { missingTables = setOf("meta") }.write()

        assertEquals(GraphRejection.UNSUPPORTED_SCHEMA, reasonOf(file))
    }

    @Test
    fun aSchemaVersionThatIsNotMajorDotMinorIsUnsupportedSchema() {
        for (text in listOf("1", "1.", ".0", "1.0.0", "one.zero", "1.x", "", "+1.0", "1.-0")) {
            val file = graph().apply { meta["schema_version"] = text }.write()
            assertEquals(
                "schema_version '$text'",
                GraphRejection.UNSUPPORTED_SCHEMA,
                reasonOf(file)
            )
            file.delete()
        }
    }

    @Test
    fun aMajorOtherThanOneIsUnsupportedSchema() {
        for (text in listOf("0.9", "2.0", "10.0", "99999999999.0")) {
            val file = graph().apply { meta["schema_version"] = text }.write()
            assertEquals(
                "schema_version '$text'",
                GraphRejection.UNSUPPORTED_SCHEMA,
                reasonOf(file)
            )
            file.delete()
        }
    }

    @Test
    fun anyMinorOfMajorOneIsAccepted() {
        for (text in listOf("1.0", "1.1", "1.42")) {
            val file = graph().apply { meta["schema_version"] = text }.write()
            SqliteGraphStore.open(file).close()
            file.delete()
        }
    }

    @Test
    fun eachOtherRequiredKeyMissingIsMissingMeta() {
        for (key in listOf("release", "base_iri", "sqlite_version", "sources")) {
            val file = graph().apply { meta.remove(key) }.write()
            assertEquals("missing $key", GraphRejection.MISSING_META, reasonOf(file))
            file.delete()
        }
    }

    @Test
    fun aRequiredKeyThatIsEmptyIsMissingMeta() {
        for (key in listOf("release", "base_iri", "sqlite_version", "sources")) {
            val file = graph().apply { meta[key] = "" }.write()
            assertEquals("empty $key", GraphRejection.MISSING_META, reasonOf(file))
            file.delete()
        }
    }

    @Test
    fun aReleaseThatIsNotTheFolderNameIsReleaseMismatch() {
        val file = InventedGraphFile(folder.root, "release-two").write()
        val wrong = graph().apply { meta["release"] = "release-two" }.write()

        assertEquals(GraphRejection.RELEASE_MISMATCH, reasonOf(wrong))
        assertEquals(GraphRejection.RELEASE_MISMATCH, reasonOf(file))
    }

    @Test
    fun aMissingTableIsMissingTable() {
        for (table in InventedGraphFile.TABLES.keys - "meta") {
            val file = graph().apply { missingTables = setOf(table) }.write()
            assertEquals("missing $table", GraphRejection.MISSING_TABLE, reasonOf(file))
            file.delete()
        }
    }

    @Test
    fun theChecksRunInTheOrderOfTheAdr() {
        val schemaBeforeMeta = graph().apply {
            meta["schema_version"] = "2.0"
            meta.remove("base_iri")
        }.write()
        assertEquals(GraphRejection.UNSUPPORTED_SCHEMA, reasonOf(schemaBeforeMeta))
        schemaBeforeMeta.delete()

        val metaBeforeRelease = graph().apply {
            meta.remove("sources")
            meta["release"] = "other"
        }.write()
        assertEquals(GraphRejection.MISSING_META, reasonOf(metaBeforeRelease))
        metaBeforeRelease.delete()

        val releaseBeforeTable =
            graph().apply {
                meta["release"] = "other"
                missingTables = setOf("edge")
            }.write()
        assertEquals(GraphRejection.RELEASE_MISMATCH, reasonOf(releaseBeforeTable))
    }

    @Test
    fun theDatabaseIsClosedWhenTheChecksFailInAnyWay() {
        var opened: SQLiteDatabase? = null
        val file = graph().write()

        try {
            SqliteGraphStore.open(file) { db, _ ->
                opened = db
                error("a failure that is not a rejection")
            }
            fail("the failure was swallowed")
        } catch (expected: IllegalStateException) {
            assertEquals("a failure that is not a rejection", expected.message)
        }

        assertEquals(false, opened!!.isOpen)
    }

    @Test
    fun aRejectedFileIsNotChangedAndLeavesNoOtherFile() {
        val file = graph().apply { missingTables = setOf("edge") }.write()
        val before = file.readBytes()

        reasonOf(file)

        assertEquals(before.toList(), file.readBytes().toList())
        assertEquals(listOf("graph.sqlite"), file.parentFile!!.list()!!.sorted())
    }

    private companion object {
        const val JUNK_BYTES = 4096
    }
}
