package io.github.gamug.evangeliza.spike

import android.os.Bundle
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry

/** Ordered key=value results. Each is logged under [TAG]; [send] adds them to the instrumentation status. */
class BenchmarkReport {
    private val values = LinkedHashMap<String, String>()

    fun put(key: String, value: Any?) {
        values[key] = value.toString()
        Log.i(TAG, "$key=$value")
    }

    fun putSummary(prefix: String, s: Summary) {
        put("$prefix.p50Ms", formatMs(s.p50))
        put("$prefix.p95Ms", formatMs(s.p95))
        put("$prefix.maxMs", formatMs(s.max))
        put("$prefix.meanMs", formatMs(s.mean))
        put("$prefix.n", s.n)
    }

    /** A raw numeric line; never holds query or verse text. */
    fun raw(line: String) {
        Log.i(TAG, "raw,$line")
    }

    fun send() {
        val bundle = Bundle()
        values.forEach { (k, v) -> bundle.putString(k, v) }
        InstrumentationRegistry.getInstrumentation().sendStatus(IN_PROGRESS, bundle)
    }

    companion object {
        const val TAG = "Rsk001Spike"
        private const val IN_PROGRESS = 2
    }
}
