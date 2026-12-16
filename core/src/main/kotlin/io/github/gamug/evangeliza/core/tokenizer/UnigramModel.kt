package io.github.gamug.evangeliza.core.tokenizer

private const val UNK_PENALTY = 10.0
private const val NO_NODE = -1

/** The vocabulary of a Unigram model: [pieces] with their [scores], and the id of the unknown piece. */
internal class UnigramVocabulary(val pieces: List<String>, val scores: DoubleArray, val unkId: Int)

/** A node of the best path: piece [id] over the range [start] until [end], or [UNKNOWN]. */
private class Node(val start: Int, val end: Int, val id: Int) {
    companion object {
        const val UNKNOWN = -1
    }
}

/** The best-path table of one piece, indexed by UTF-16 position. */
private class Lattice(length: Int) {
    val best = DoubleArray(length + 1)
    val from = IntArray(length + 1) { NO_NODE }
    val ids = IntArray(length + 1) { Node.UNKNOWN }

    /** Keeps the node that ends at [end] when it scores strictly higher than the current one. */
    fun offer(start: Int, end: Int, id: Int, score: Double) {
        val candidate = best[start] + score
        if (from[end] == NO_NODE || candidate > best[end]) {
            best[end] = candidate
            from[end] = start
            ids[end] = id
        }
    }
}

/** The Unigram model of tokenizer.json: Viterbi over the vocabulary scores, with fused unknown pieces. */
internal class UnigramModel(private val vocabulary: UnigramVocabulary) {
    private val pieceToId = HashMap<String, Int>(vocabulary.pieces.size * 2)
    private val maxPieceLength: Int
    private val unkScore: Double

    init {
        vocabulary.pieces.forEachIndexed { id, piece -> pieceToId[piece] = id }
        maxPieceLength = vocabulary.pieces.maxOfOrNull { it.length } ?: 0
        unkScore = (vocabulary.scores.minOrNull() ?: 0.0) - UNK_PENALTY
    }

    /** Returns the ids of [piece], the best segmentation by total score. */
    fun encode(piece: String): IntArray {
        val lattice = buildLattice(piece)
        return fuseUnknown(backtrack(lattice, piece.length)).map { toId(piece, it) }.toIntArray()
    }

    private fun buildLattice(piece: String): Lattice {
        val lattice = Lattice(piece.length)
        var start = 0
        while (start < piece.length) {
            val codePointLength = Character.charCount(piece.codePointAt(start))
            var single = false
            for (length in 1..minOf(maxPieceLength, piece.length - start)) {
                val id = pieceToId[piece.substring(start, start + length)] ?: continue
                lattice.offer(start, start + length, id, vocabulary.scores[id])
                if (length == codePointLength) single = true
            }
            if (!single) lattice.offer(start, start + codePointLength, Node.UNKNOWN, unkScore)
            start += codePointLength
        }
        return lattice
    }

    private fun backtrack(lattice: Lattice, length: Int): List<Node> {
        val nodes = ArrayList<Node>()
        var end = length
        while (end > 0) {
            val start = lattice.from[end]
            nodes.add(Node(start, end, lattice.ids[end]))
            end = start
        }
        nodes.reverse()
        return nodes
    }

    // Consecutive unknown nodes become one node, so that one run of rare characters is one <unk>.
    private fun fuseUnknown(nodes: List<Node>): List<Node> {
        val fused = ArrayList<Node>()
        for (node in nodes) {
            val last = fused.lastOrNull()
            if (node.id == Node.UNKNOWN && last != null && last.id == Node.UNKNOWN) {
                fused[fused.size - 1] = Node(last.start, node.end, Node.UNKNOWN)
            } else {
                fused.add(node)
            }
        }
        return fused
    }

    private fun toId(piece: String, node: Node): Int = if (node.id !=
        Node.UNKNOWN
    ) {
        node.id
    } else {
        pieceToId[piece.substring(node.start, node.end)]
            ?: vocabulary.unkId
    }
}
