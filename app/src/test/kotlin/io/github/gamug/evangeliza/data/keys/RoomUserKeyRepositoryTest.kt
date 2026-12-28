package io.github.gamug.evangeliza.data.keys

import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.SecretCipher
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val KEY = "fake-key-for-tests"
private const val NEW_KEY = "other-fake-key-for-tests"

/** Test helper: a cipher that fails every encryption. */
private object FailingCipher : SecretCipher {
    override suspend fun encrypt(plain: Secret, context: String): String =
        throw DomainException(ErrorCode.STORAGE, "keystore failed")

    override suspend fun decrypt(stored: String, context: String): Secret =
        throw DomainException(ErrorCode.AUTHENTICATION, "unreadable")
}

@RunWith(RobolectricTestRunner::class)
class RoomUserKeyRepositoryTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val dao = database.settingDao()
    private val cipher = AesGcmSecretCipher(TestAesKeys())
    private val repository = RoomUserKeyRepository(dao, cipher)

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun anAbsentKeyIsNull() = runBlocking {
        assertNull(repository.get("deepseek"))
    }

    @Test
    fun storesAndReadsAKey() = runBlocking {
        repository.put("deepseek", Secret(KEY))

        assertEquals(KEY, repository.get("deepseek")?.reveal())
    }

    @Test
    fun theRowHoldsCiphertextUnderTheProviderName() = runBlocking {
        repository.put("deepseek", Secret(KEY))

        val row = dao.value("ai.user_key.deepseek")

        assertNotNull(row)
        assertFalse(KEY in row.orEmpty())
        assertTrue(row.orEmpty().startsWith("1:"))
    }

    @Test
    fun eachProviderHasItsOwnKey() = runBlocking {
        repository.put("deepseek", Secret(KEY))
        repository.put("openai", Secret(NEW_KEY))

        assertEquals(KEY, repository.get("deepseek")?.reveal())
        assertEquals(NEW_KEY, repository.get("openai")?.reveal())
    }

    @Test
    fun aSecondPutReplacesTheKey() = runBlocking {
        repository.put("deepseek", Secret(KEY))
        repository.put("deepseek", Secret(NEW_KEY))

        assertEquals(NEW_KEY, repository.get("deepseek")?.reveal())
    }

    @Test
    fun removeDeletesOnlyThatProvidersKey() = runBlocking {
        repository.put("deepseek", Secret(KEY))
        repository.put("openai", Secret(NEW_KEY))

        repository.remove("deepseek")

        assertNull(repository.get("deepseek"))
        assertNull(dao.value("ai.user_key.deepseek"))
        assertEquals(NEW_KEY, repository.get("openai")?.reveal())
    }

    @Test
    fun removingAnAbsentKeyIsHarmless() = runBlocking {
        repository.remove("deepseek")

        assertNull(repository.get("deepseek"))
    }

    @Test
    fun aFailedSaveKeepsThePreviousKey() = runBlocking {
        repository.put("deepseek", Secret(KEY))

        val failing = RoomUserKeyRepository(dao, FailingCipher)
        val error = assertThrows(DomainException::class.java) {
            runBlocking { failing.put("deepseek", Secret(NEW_KEY)) }
        }

        assertEquals(ErrorCode.STORAGE, error.code)
        assertEquals(KEY, repository.get("deepseek")?.reveal())
    }

    @Test
    fun aRowCopiedToAnotherProviderIsUnreadable() = runBlocking {
        repository.put("deepseek", Secret(KEY))
        dao.put("ai.user_key.openai", dao.value("ai.user_key.deepseek").orEmpty())

        val error = assertThrows(DomainException::class.java) {
            runBlocking { repository.get("openai") }
        }

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
        assertNotNull(dao.value("ai.user_key.openai"))
    }

    @Test
    fun aDamagedRowIsUnreadableAndStays() = runBlocking {
        dao.put("ai.user_key.deepseek", "garbage")

        val error = assertThrows(DomainException::class.java) {
            runBlocking { repository.get("deepseek") }
        }

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
        assertEquals("garbage", dao.value("ai.user_key.deepseek"))
    }
}
