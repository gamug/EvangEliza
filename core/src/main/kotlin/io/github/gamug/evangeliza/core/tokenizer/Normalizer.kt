package io.github.gamug.evangeliza.core.tokenizer

private const val MAX_CLUSTER_BYTES = 6
private const val SPACE = ' '

/** The normalizer sequence of tokenizer.json: the Precompiled charsmap, then Replace(" {2,}" -> " "). */
internal class Normalizer(private val charsMap: PrecompiledCharsMap) {
    /** Returns [text] normalized. */
    fun normalize(text: String): String = collapseSpaces(applyCharsMap(text))

    private fun applyCharsMap(text: String): String {
        val out = StringBuilder(text.length)
        for (cluster in splitGraphemes(text)) out.append(mapCluster(cluster))
        return out.toString()
    }

    // A short cluster is replaced as a whole by the rule of its shortest matching prefix, as the
    // pinned tokenizer does; any other cluster is mapped one code point at a time.
    private fun mapCluster(cluster: String): String {
        if (cluster.toByteArray(Charsets.UTF_8).size < MAX_CLUSTER_BYTES) {
            val whole = charsMap.transform(cluster)
            if (whole != null) return whole
        }
        val out = StringBuilder(cluster.length)
        var index = 0
        while (index < cluster.length) {
            val end = index + Character.charCount(cluster.codePointAt(index))
            val codePoint = cluster.substring(index, end)
            out.append(charsMap.transform(codePoint) ?: codePoint)
            index = end
        }
        return out.toString()
    }

    private fun collapseSpaces(text: String): String {
        val out = StringBuilder(text.length)
        for (c in text) {
            if (c != SPACE || out.isEmpty() || out[out.length - 1] != SPACE) out.append(c)
        }
        return out.toString()
    }
}
