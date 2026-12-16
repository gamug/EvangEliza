package io.github.gamug.evangeliza.core.tokenizer

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64

private const val OFFSET_LIMIT = 1 shl 21
private const val OFFSET_SHIFT = 10
private const val LEAF_FLAG = 1 shl 8

private class TrieNode {
    val children = java.util.TreeMap<Int, TrieNode>()
    var value: Int? = null
}

/** Test helper that builds darts-clone double-array units and charsmap blobs for the trie tests. */
internal object DoubleArrayBuilder {
    /** The units of a trie that maps each key (UTF-8 bytes of the string) to its value. */
    fun units(keys: Map<String, Int>): IntArray {
        val root = TrieNode()
        for ((key, value) in keys) {
            var node = root
            for (byte in key.toByteArray(Charsets.UTF_8)) {
                node = node.children.getOrPut(byte.toInt() and 0xFF) { TrieNode() }
            }
            node.value = value
        }
        val units = HashMap<Int, Int>()
        val used = hashSetOf(0)
        val queue = ArrayDeque<Pair<TrieNode, Int>>()
        queue.add(root to 0)
        while (queue.isNotEmpty()) {
            val (node, index) = queue.removeFirst()
            val labels =
                node.children.keys.toList() + listOfNotNull(if (node.value != null) 0 else null)
            val offset = (1 until OFFSET_LIMIT).first { o ->
                labels.all {
                    (index xor o xor it) !in
                        used
                }
            }
            labels.forEach { used.add(index xor offset xor it) }
            val leaf = if (node.value != null) LEAF_FLAG else 0
            units[index] = (units[index] ?: 0) or (offset shl OFFSET_SHIFT) or leaf
            node.value?.let { units[index xor offset] = it or Int.MIN_VALUE }
            for ((label, child) in node.children) {
                val childIndex = index xor offset xor label
                units[childIndex] = label
                queue.add(child to childIndex)
            }
        }
        return IntArray(units.keys.max() + 1) { units[it] ?: 0 }
    }

    /** A charsmap blob: trie size, trie units, then NUL-terminated replacements of [rules]. */
    fun charsMapBlob(rules: Map<String, String>): ByteArray {
        val blob = ByteArrayOutputStream()
        val keys = LinkedHashMap<String, Int>()
        for ((source, replacement) in rules) {
            keys[source] = blob.size()
            blob.write(replacement.toByteArray(Charsets.UTF_8))
            blob.write(0)
        }
        val units = units(keys)
        val out = ByteBuffer.allocate(
            4 + units.size * 4 + blob.size()
        ).order(ByteOrder.LITTLE_ENDIAN)
        out.putInt(units.size * 4)
        units.forEach { out.putInt(it) }
        out.put(blob.toByteArray())
        return out.array()
    }

    fun charsMapBase64(rules: Map<String, String>): String =
        Base64.getEncoder().encodeToString(charsMapBlob(rules))
}
