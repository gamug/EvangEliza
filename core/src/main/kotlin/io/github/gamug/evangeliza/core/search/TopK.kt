package io.github.gamug.evangeliza.core.search

/** Selection of the best-scoring vectors with a fixed-size min-heap, O(n log k). */
object TopK {
    /**
     * score(i) = dots[i] * vectors.scale(i) * queryScale. Returns min(k, count) hits, best first;
     * equal scores: lower index first. Throws [IllegalArgumentException]: k < 1 or dots.size != count.
     */
    fun select(dots: IntArray, vectors: Int8Vectors, queryScale: Float, k: Int): List<SearchHit> {
        require(k >= 1) { "k must be at least 1: $k" }
        require(dots.size == vectors.count) {
            "dots has ${dots.size} values, expected ${vectors.count}"
        }
        val heap = MinHeap(minOf(k, dots.size))
        for (i in dots.indices) {
            heap.offer(i, dots[i] * vectors.scale(i) * queryScale)
        }
        return heap.sortedHits()
    }
}

/** Heap of at most `capacity` hits whose root is the worst one kept. */
private class MinHeap(private val capacity: Int) {
    private val indices = IntArray(capacity)
    private val scores = FloatArray(capacity)
    private var size = 0

    fun offer(index: Int, score: Float) {
        if (size < capacity) {
            indices[size] = index
            scores[size] = score
            siftUp(size)
            size++
        } else if (capacity > 0 && isBetter(score, index, scores[0], indices[0])) {
            indices[0] = index
            scores[0] = score
            siftDown(0)
        }
    }

    fun sortedHits(): List<SearchHit> = (0 until size)
        .map { SearchHit(indices[it], scores[it]) }
        .sortedWith(compareByDescending<SearchHit> { it.score }.thenBy { it.index })

    private fun isBetter(score: Float, index: Int, otherScore: Float, otherIndex: Int): Boolean =
        score > otherScore || (score == otherScore && index < otherIndex)

    private fun isWorse(a: Int, b: Int): Boolean =
        isBetter(scores[b], indices[b], scores[a], indices[a])

    private fun siftUp(start: Int) {
        var child = start
        while (child > 0) {
            val parent = (child - 1) / 2
            if (!isWorse(child, parent)) return
            swap(child, parent)
            child = parent
        }
    }

    private fun siftDown(start: Int) {
        var parent = start
        while (true) {
            val left = 2 * parent + 1
            if (left >= size) return
            val right = left + 1
            val worst = if (right < size && isWorse(right, left)) right else left
            if (!isWorse(worst, parent)) return
            swap(worst, parent)
            parent = worst
        }
    }

    private fun swap(a: Int, b: Int) {
        val i = indices[a]
        indices[a] = indices[b]
        indices[b] = i
        val s = scores[a]
        scores[a] = scores[b]
        scores[b] = s
    }
}
