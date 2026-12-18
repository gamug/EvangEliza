package io.github.gamug.evangeliza.spike

import android.app.ActivityManager
import android.content.Context
import java.nio.ByteBuffer

/** What [MemoryBallast.apply] reached. */
class BallastResult(val ballastMb: Long, val availMemAfterMb: Long, val stopReason: String)

/**
 * Limits the memory left to the model and the vectors: allocates 64 MB direct buffers of incompressible
 * xorshift bytes (zero pages would be compressed away by zram) until the available memory is at or below
 * the target. Stops early at a size cap, when the system reports low memory, or on out of memory.
 */
class MemoryBallast(context: Context) {
    private val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val chunks = ArrayList<ByteBuffer>()

    fun apply(targetAvailMb: Long, maxMb: Long): BallastResult {
        var reason = stopReason(targetAvailMb, maxMb)
        while (reason == null) {
            reason =
                try {
                    chunks.add(filledChunk(chunks.size + 1L))
                    stopReason(targetAvailMb, maxMb)
                } catch (e: OutOfMemoryError) {
                    "outOfMemory: ${e.javaClass.simpleName}"
                }
        }
        return BallastResult(chunks.size * CHUNK_MB, memoryInfo().availMem / BYTES_PER_MB, reason)
    }

    /** The reason to stop allocating, or null to allocate another chunk. */
    private fun stopReason(targetAvailMb: Long, maxMb: Long): String? {
        val info = memoryInfo()
        return when {
            info.availMem / BYTES_PER_MB <= targetAvailMb -> REASON_TARGET
            info.lowMemory -> "lowMemory"
            chunks.size * CHUNK_MB >= maxMb -> "max"
            else -> null
        }
    }

    /** Drops the buffers; the memory returns to the system when the garbage collector frees them. */
    fun release() {
        chunks.clear()
    }

    private fun memoryInfo(): ActivityManager.MemoryInfo =
        ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }

    private fun filledChunk(seed: Long): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect((CHUNK_MB * BYTES_PER_MB).toInt())
        var state = seed * GOLDEN + 1
        while (buffer.remaining() >= Long.SIZE_BYTES) {
            state = state xor (state shl 13)
            state = state xor (state ushr 7)
            state = state xor (state shl 17)
            buffer.putLong(state)
        }
        return buffer
    }

    private companion object {
        const val CHUNK_MB = 64L
        const val BYTES_PER_MB = 1024L * 1024L
        const val GOLDEN = -7046029254386353131L
        const val REASON_TARGET = "target"
    }
}
