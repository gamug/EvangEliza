package io.github.gamug.evangeliza.core.index

import java.nio.Buffer
import java.nio.ByteBuffer

/**
 * A view of bytes [start, end) of this buffer's content, with the original untouched. The limit and position are
 * set through a [Buffer]-typed value, because ByteBuffer.position(int) is a covariant override that Android before
 * API 28 does not have.
 */
internal fun ByteBuffer.region(start: Int, end: Int): ByteBuffer {
    val view = duplicate()
    val plain: Buffer = view
    plain.limit(end)
    plain.position(start)
    return view
}
