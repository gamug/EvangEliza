package io.github.gamug.evangeliza.data.embedding

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

/** Checks on a device that turning ORT telemetry off does not throw and keeps one shared environment. */
@RunWith(AndroidJUnit4::class)
class OrtEnvironmentsDeviceTest {
    @Test
    fun sharedDisablesTelemetryWithoutThrowingAndReturnsTheSameInstance() {
        assertSame(OrtEnvironments.shared(), OrtEnvironments.shared())
    }
}
