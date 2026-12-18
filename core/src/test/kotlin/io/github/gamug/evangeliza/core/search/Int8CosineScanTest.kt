package io.github.gamug.evangeliza.core.search

import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import java.util.Random
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Int8CosineScanTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dimension = 384

    private fun unitGaussian(random: Random): FloatArray = normalize(
        FloatArray(dimension) {
            random.nextGaussian().toFloat()
        }
    )

    private fun normalize(v: FloatArray): FloatArray {
        val norm = sqrt(v.sumOf { (it * it).toDouble() }).toFloat()
        return FloatArray(v.size) { v[it] / norm }
    }

    private fun dot(a: FloatArray, b: FloatArray): Float = a.indices.sumOf {
        (a[it] * b[it]).toDouble()
    }.toFloat()

    private class Store(val heap: HeapInt8Vectors, val data: ByteArray, val scales: FloatArray)

    private fun store(vectors: List<FloatArray>): Store {
        val quantized = vectors.map { Int8Quantizer.quantize(it) }
        val data = ByteArray(vectors.size * dimension)
        quantized.forEachIndexed { i, q -> q.values.copyInto(data, i * dimension) }
        val scales = FloatArray(vectors.size) { quantized[it].scale }
        return Store(HeapInt8Vectors(data, scales, dimension), data, scales)
    }

    private fun <T> withMapped(store: Store, block: (BufferInt8Vectors) -> T): T {
        val file = folder.newFile()
        file.writeBytes(store.data)
        FileChannel.open(file.toPath(), StandardOpenOption.READ).use { channel ->
            val mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size())
            return block(BufferInt8Vectors(mapped, store.scales, dimension))
        }
    }

    private fun plantedSetup(): Triple<FloatArray, List<FloatArray>, List<Int>> {
        val random = Random(42)
        val query = unitGaussian(random)
        val vectors = MutableList(2000) { unitGaussian(random) }
        val other = unitGaussian(random)
        val along = dot(other, query)
        val orthogonal = normalize(FloatArray(dimension) { other[it] - along * query[it] })
        val planted = (0 until 15).map { i ->
            val c = 0.95f - 0.03f * i
            val s = sqrt(1f - c * c)
            normalize(FloatArray(dimension) { query[it] * c + orthogonal[it] * s })
        }
        val positions = List(15) { 100 + it * 120 }
        positions.forEachIndexed { i, pos -> vectors[pos] = planted[i] }
        return Triple(query, vectors, positions)
    }

    @Test
    fun matchesFloatReferenceOrderOnPlantedNeighbours() {
        val (query, vectors, positions) = plantedSetup()
        val reference = vectors.indices.sortedByDescending { dot(vectors[it], query) }.take(15)
        assertEquals(positions, reference)
        val store = store(vectors)
        assertEquals(reference, Int8CosineScan(store.heap).search(query, 15).map { it.index })
        withMapped(store) { mapped ->
            assertEquals(reference, Int8CosineScan(mapped).search(query, 15).map { it.index })
        }
    }

    @Test
    fun scoresStayWithinToleranceOfFloatCosine() {
        val (query, vectors, _) = plantedSetup()
        val hits = Int8CosineScan(store(vectors).heap).search(query, 15)
        assertEquals(15, hits.size)
        for (hit in hits) {
            assertTrue(Math.abs(hit.score - dot(vectors[hit.index], query)) <= 0.02f)
        }
    }

    @Test
    fun heapAndMappedStoresGiveIdenticalHits() {
        val random = Random(7)
        val store = store(List(5000) { unitGaussian(random) })
        val queries = List(10) { unitGaussian(random) }
        val heapHits = queries.map { Int8CosineScan(store.heap).search(it, 15) }
        withMapped(store) { mapped ->
            assertEquals(heapHits, queries.map { Int8CosineScan(mapped).search(it, 15) })
        }
    }
}
