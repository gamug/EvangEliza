package io.github.gamug.evangeliza.spike

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.SharedMemory
import androidx.annotation.RequiresApi
import java.nio.ByteBuffer

/** What [MemoryBallast.apply] reached. */
class BallastResult(val ballastMb: Long, val availMemAfterMb: Long, val stopReason: String)

/**
 * Limits the memory left to the model and the vectors: allocates 64 MB chunks of incompressible
 * xorshift bytes (zero pages would be compressed away by zram) until the available memory is at or below
 * the target. From API 27 the chunks are mapped [SharedMemory], which is outside the Java heap limit that
 * caps direct buffers; on API 26 it falls back to direct buffers. Stops early at a size cap, when the
 * system reports low memory, or on any allocation failure.
 */
class MemoryBallast(context: Context) {
    private val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val chunks = ArrayList<BallastChunk>()

    fun apply(targetAvailMb: Long, maxMb: Long): BallastResult {
        var reason = stopReason(targetAvailMb, maxMb)
        while (reason == null) {
            reason =
                try {
                    chunks.add(filledChunk(chunks.size + 1L))
                    stopReason(targetAvailMb, maxMb)
                } catch (e: OutOfMemoryError) {
                    "outOfMemory: ${e.javaClass.simpleName}"
                } catch (e: java.io.IOException) {
                    "failure: ${e.javaClass.simpleName}"
                } catch (e: android.system.ErrnoException) {
                    "failure: ${e.javaClass.simpleName}"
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

    /** Unmaps and closes the chunks so the memory returns to the system. */
    fun release() {
        chunks.forEach { it.close() }
        chunks.clear()
    }

    private fun memoryInfo(): ActivityManager.MemoryInfo =
        ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }

    private fun filledChunk(seed: Long): BallastChunk {
        val size = (CHUNK_MB * BYTES_PER_MB).toInt()
        val chunk =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                sharedChunk(seed, size)
            } else {
                BallastChunk(ByteBuffer.allocateDirect(size), null)
            }
        var state = seed * GOLDEN + 1
        val buffer = chunk.buffer
        while (buffer.remaining() >= Long.SIZE_BYTES) {
            state = state xor (state shl 13)
            state = state xor (state ushr 7)
            state = state xor (state shl 17)
            buffer.putLong(state)
        }
        return chunk
    }

    @RequiresApi(Build.VERSION_CODES.O_MR1)
    private fun sharedChunk(seed: Long, size: Int): BallastChunk {
        val memory = SharedMemory.create("ballast-$seed", size)
        return try {
            BallastChunk(memory.mapReadWrite(), memory)
        } catch (e: android.system.ErrnoException) {
            memory.close()
            throw e
        }
    }

    private companion object {
        const val CHUNK_MB = 64L
        const val BYTES_PER_MB = 1024L * 1024L
        const val GOLDEN = -7046029254386353131L
        const val REASON_TARGET = "target"
    }
}

/** One ballast chunk; [memory] is null for the direct-buffer fallback. */
class BallastChunk(val buffer: ByteBuffer, private val memory: SharedMemory?) {
    fun close() {
        if (memory != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            SharedMemory.unmap(buffer)
            memory.close()
        }
    }
}
