package io.github.gamug.evangeliza.data.db

import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingDaoTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val dao = database.settingDao()

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun anAbsentKeyHasNoValue() = runTest {
        assertNull(dao.value("a"))
    }

    @Test
    fun putStoresAndReplaces() = runTest {
        dao.put("a", "one")
        dao.put("b", "other")
        dao.put("a", "two")

        assertEquals("two", dao.value("a"))
        assertEquals("other", dao.value("b"))
    }
}
