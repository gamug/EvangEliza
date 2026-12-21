package io.github.gamug.evangeliza.data.embedding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class OrtEnvironmentsTest {
    @Test
    fun telemetryIsDisabledOnTheCreatedEnvironmentBeforeItIsReturned() {
        val events = mutableListOf<String>()
        val created = Any()

        val result =
            OrtEnvironments.prepare(
                create = {
                    events += "created"
                    created
                },
                disableTelemetry = {
                    assertSame(created, it)
                    events += "disabled"
                }
            )

        assertEquals(listOf("created", "disabled"), events)
        assertSame(created, result)
    }
}
