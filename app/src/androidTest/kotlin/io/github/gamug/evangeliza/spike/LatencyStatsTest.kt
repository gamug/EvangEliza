package io.github.gamug.evangeliza.spike

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the percentile rule of the RSK-001 harness. Needs no model. */
@RunWith(AndroidJUnit4::class)
class LatencyStatsTest {
    @Test
    fun p95OfOneToHundredIs95() {
        val ns = LongArray(100) { (it + 1) * 1_000_000L }
        assertEquals(95_000_000L, nearestRank(ns.sortedArray(), 0.95))
        val s = summary(ns)
        assertEquals(95.0, s.p95, 1e-9)
        assertEquals(50.0, s.p50, 1e-9)
        assertEquals(100.0, s.max, 1e-9)
        assertEquals(50.5, s.mean, 1e-9)
        assertEquals(100, s.n)
    }

    @Test
    fun singleSampleIsEveryPercentile() {
        val s = summary(longArrayOf(7_000_000L))
        assertEquals(7.0, s.p50, 1e-9)
        assertEquals(7.0, s.p95, 1e-9)
        assertEquals(7.0, s.max, 1e-9)
        assertEquals(7.0, s.mean, 1e-9)
        assertEquals(1, s.n)
    }
}
