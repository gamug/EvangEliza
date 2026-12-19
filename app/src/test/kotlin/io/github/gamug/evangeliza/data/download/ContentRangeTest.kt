package io.github.gamug.evangeliza.data.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContentRangeTest {
    @Test
    fun parsesAValidHeader() {
        assertEquals(ContentRange(100, 199, 200), ContentRange.parse("bytes 100-199/200"))
    }

    @Test
    fun refusesMalformedHeaders() {
        listOf("bytes 100-199", "bytes a-b/c", "items 1-2/3", "bytes 1-2/3 extra", "").forEach {
            assertNull(it, ContentRange.parse(it))
        }
    }

    @Test
    fun refusesTheUnknownForms() {
        assertNull(ContentRange.parse("bytes */200"))
        assertNull(ContentRange.parse("bytes 1-2/*"))
    }

    @Test
    fun refusesAMissingHeader() {
        assertNull(ContentRange.parse(null))
    }

    @Test
    fun refusesNumbersThatDoNotFitALong() {
        assertNull(ContentRange.parse("bytes 1-2/99999999999999999999"))
    }
}
