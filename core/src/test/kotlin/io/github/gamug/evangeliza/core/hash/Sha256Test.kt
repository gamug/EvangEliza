package io.github.gamug.evangeliza.core.hash

import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Sha256Test {
    @get:Rule
    val folder = TemporaryFolder()

    private val abc = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    private val empty = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"

    @Test
    fun knownVectors() {
        assertEquals(abc, Sha256.hex(Sha256.digest("abc".toByteArray())))
        assertEquals(empty, Sha256.hex(Sha256.digest(ByteArray(0))))
    }

    @Test
    fun bufferDigestDoesNotMoveThePosition() {
        val buffer = ByteBuffer.wrap("xxabcxx".toByteArray())
        buffer.position(2).limit(5)
        assertEquals(abc, Sha256.hex(Sha256.digest(buffer)))
        assertEquals(2, buffer.position())
        assertEquals(5, buffer.limit())
    }

    @Test
    fun fileDigestStreamsMoreThanOneChunk() {
        val data = ByteArray(200_000) { (it % 251).toByte() }
        val file = folder.newFile("big.bin").also { it.writeBytes(data) }
        assertArrayEquals(Sha256.digest(data), Sha256.ofFile(file))
        assertEquals(empty, Sha256.hex(Sha256.ofFile(folder.newFile("empty.bin"))))
    }

    @Test
    fun hexRoundTrips() {
        assertArrayEquals(Sha256.digest("abc".toByteArray()), Sha256.fromHex(abc))
        assertEquals("00ff10", Sha256.hex(byteArrayOf(0, -1, 16)))
    }

    @Test
    fun fromHexRejectsBadInput() {
        assertThrows(IllegalArgumentException::class.java) { Sha256.fromHex("abc") }
        assertThrows(IllegalArgumentException::class.java) { Sha256.fromHex(abc.uppercase()) }
        assertThrows(IllegalArgumentException::class.java) { Sha256.fromHex("g" + abc.drop(1)) }
    }
}
