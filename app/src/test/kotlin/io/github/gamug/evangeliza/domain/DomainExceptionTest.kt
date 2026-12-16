package io.github.gamug.evangeliza.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class DomainExceptionTest {
    @Test
    fun keepsCodeMessageAndCause() {
        val cause = IllegalStateException("root")
        val error = DomainException(ErrorCode.NETWORK, "offline", cause)
        assertEquals(ErrorCode.NETWORK, error.code)
        assertEquals("offline", error.message)
        assertSame(cause, error.cause)
    }

    @Test
    fun causeDefaultsToNull() {
        assertNull(DomainException(ErrorCode.VALIDATION, "bad").cause)
    }

    @Test
    fun travelsThroughResult() {
        val result = runCatching { throw DomainException(ErrorCode.STORAGE, "disk") }
        val error = result.exceptionOrNull() as? DomainException
        assertEquals(ErrorCode.STORAGE, error?.code)
    }
}
