package io.github.gamug.evangeliza.spike

import io.github.gamug.evangeliza.core.search.Int8Quantizer
import io.github.gamug.evangeliza.core.search.Int8Vectors
import io.github.gamug.evangeliza.core.search.QuantizedVector
import io.github.gamug.evangeliza.core.search.SearchHit
import io.github.gamug.evangeliza.core.search.TopK
import io.github.gamug.evangeliza.core.tokenizer.E5Tokenizer
import io.github.gamug.evangeliza.core.tokenizer.queryInput
import io.github.gamug.evangeliza.data.embedding.OnnxEmbedder
import kotlinx.coroutines.runBlocking

/** Timings in nanoseconds of one query through both access modes. */
class Sample {
    var tokens = 0
    var tokenizeNs = 0L
    var embedNs = 0L
    var quantizeNs = 0L
    var heapScanNs = 0L
    var heapTopKNs = 0L
    var mmapScanNs = 0L
    var mmapTopKNs = 0L
    var hitsEqual = false

    val e2eHeapNs: Long get() = tokenizeNs + embedNs + quantizeNs + heapScanNs + heapTopKNs
    val e2eMmapNs: Long get() = tokenizeNs + embedNs + quantizeNs + mmapScanNs + mmapTopKNs
}

/** The search pipeline of one query: tokenize, embed, quantize, then scan and top-k in each access mode. */
class BenchmarkPipeline(
    private val tokenizer: E5Tokenizer,
    private val embedder: OnnxEmbedder,
    private val heap: Int8Vectors,
    private val mmap: Int8Vectors
) {
    private val heapDots = IntArray(heap.count)
    private val mmapDots = IntArray(mmap.count)

    /** Runs [query] once; [mmapFirst] chooses which access mode is scanned first. */
    fun run(query: String, mmapFirst: Boolean): Sample {
        val sample = Sample()
        val ids = timed { tokenizer.encode(queryInput(query)) }
        sample.tokenizeNs = ids.ns
        sample.tokens = ids.value.size
        val vector = timed { runBlocking { embedder.embed(ids.value) } }
        sample.embedNs = vector.ns
        val quantized = timed { Int8Quantizer.quantize(vector.value) }
        sample.quantizeNs = quantized.ns
        val times = LongArray(MODES * 2)
        val heapHits: List<SearchHit>
        val mmapHits: List<SearchHit>
        if (mmapFirst) {
            mmapHits = scan(mmap, mmapDots, quantized.value, times, MMAP_AT)
            heapHits = scan(heap, heapDots, quantized.value, times, HEAP_AT)
        } else {
            heapHits = scan(heap, heapDots, quantized.value, times, HEAP_AT)
            mmapHits = scan(mmap, mmapDots, quantized.value, times, MMAP_AT)
        }
        sample.heapScanNs = times[HEAP_AT]
        sample.heapTopKNs = times[HEAP_AT + 1]
        sample.mmapScanNs = times[MMAP_AT]
        sample.mmapTopKNs = times[MMAP_AT + 1]
        sample.hitsEqual = heapHits == mmapHits
        return sample
    }

    private fun scan(
        vectors: Int8Vectors,
        dots: IntArray,
        query: QuantizedVector,
        times: LongArray,
        at: Int
    ): List<SearchHit> {
        times[at] = timed { vectors.dotAll(query.values, dots) }.ns
        val top = timed { TopK.select(dots, vectors, query.scale, K) }
        times[at + 1] = top.ns
        return top.value
    }

    companion object {
        const val K = 15
        private const val MODES = 2
        private const val HEAP_AT = 0
        private const val MMAP_AT = 2
    }
}
