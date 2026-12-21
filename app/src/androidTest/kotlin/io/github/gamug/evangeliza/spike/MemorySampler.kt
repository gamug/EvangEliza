package io.github.gamug.evangeliza.spike

import android.os.Debug
import java.io.File

/** Reads memory figures of this process from `/proc/self/status`. */
object ProcStatus {
    /** The value in kB of [key] such as `VmHWM`, or -1 when absent. */
    fun kb(key: String): Long {
        val line = File("/proc/self/status").readLines().firstOrNull { it.startsWith("$key:") }
        return line?.substringAfter(':')?.trim()?.substringBefore(' ')?.toLongOrNull() ?: -1L
    }
}

/** Samples RSS, native heap and Java heap every 20 ms on a daemon thread and keeps the peaks. */
class MemorySampler {
    @Volatile private var peakRssKb = 0L

    @Volatile private var peakNativeBytes = 0L

    @Volatile private var peakJavaBytes = 0L

    @Volatile private var running = false
    private var thread: Thread? = null

    val peakRssMb: Long get() = peakRssKb / KB_PER_MB
    val peakNativeHeapMb: Long get() = peakNativeBytes / BYTES_PER_MB
    val peakJavaHeapMb: Long get() = peakJavaBytes / BYTES_PER_MB

    fun start() {
        running = true
        thread =
            Thread({ while (running) sampleOnce() }, "rsk001-sampler").apply {
                isDaemon = true
                start()
            }
    }

    fun stop() {
        running = false
        thread?.join()
        thread = null
    }

    private fun sampleOnce() {
        peakRssKb = maxOf(peakRssKb, ProcStatus.kb("VmRSS"))
        peakNativeBytes = maxOf(peakNativeBytes, Debug.getNativeHeapAllocatedSize())
        val runtime = Runtime.getRuntime()
        peakJavaBytes = maxOf(peakJavaBytes, runtime.totalMemory() - runtime.freeMemory())
        try {
            Thread.sleep(INTERVAL_MS)
        } catch (_: InterruptedException) {
            running = false
        }
    }

    private companion object {
        const val INTERVAL_MS = 20L
        const val KB_PER_MB = 1024L
        const val BYTES_PER_MB = 1024L * 1024L
    }
}
