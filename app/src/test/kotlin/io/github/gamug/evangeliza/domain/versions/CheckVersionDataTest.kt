package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.Coverage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckVersionDataTest {
    private class Held(private val integrity: VersionIntegrity?) : VersionRepository {
        override suspend fun installed(): List<InstalledVersion> = emptyList()

        override suspend fun integrity(code: String): VersionIntegrity? = integrity
    }

    private val whole = VersionIntegrity(
        coverage = Coverage.NEW_TESTAMENT,
        recordedVerseCount = 100,
        storedVerseCount = 100,
        bookNumbers = Coverage.NEW_TESTAMENT.books.toList()
    )

    private fun check(integrity: VersionIntegrity?) = runBlocking {
        CheckVersionData(Held(integrity))("zz_test")
    }

    private fun assertDamaged(integrity: VersionIntegrity?, reason: String) {
        val thrown = assertThrows(DomainException::class.java) { check(integrity) }

        assertEquals(ErrorCode.DATA_DAMAGED, thrown.code)
        assertTrue(thrown.message, thrown.message.orEmpty().startsWith("zz_test: $reason"))
    }

    @Test
    fun wholeDataPasses() {
        check(whole)
    }

    @Test
    fun noImportRecordIsDamaged() {
        assertDamaged(null, "no import record")
    }

    @Test
    fun aRecordWithoutVersesIsDamaged() {
        assertDamaged(
            whole.copy(recordedVerseCount = 0, storedVerseCount = 0),
            "the import record has no verses"
        )
    }

    @Test
    fun fewerStoredVersesThanRecordedIsDamaged() {
        assertDamaged(whole.copy(storedVerseCount = 99), "99 verses stored, 100 recorded")
    }

    @Test
    fun moreStoredVersesThanRecordedIsDamaged() {
        assertDamaged(whole.copy(storedVerseCount = 101), "101 verses stored, 100 recorded")
    }

    @Test
    fun aMissingBookIsDamaged() {
        assertDamaged(
            whole.copy(bookNumbers = whole.bookNumbers.drop(1)),
            "the stored books are not the coverage"
        )
    }

    @Test
    fun anExtraBookIsDamaged() {
        assertDamaged(
            whole.copy(bookNumbers = listOf(1) + whole.bookNumbers),
            "the stored books are not the coverage"
        )
    }
}
