package io.github.gamug.evangeliza.core.text.spelling

/** The greatest edit distance of a class B proposal. */
const val MAX_EDIT_DISTANCE = 2

/** A distance-2 proposal is kept only if the modern form is used at least this many times as often as the variant. */
const val MIN_RATIO_DISTANCE_2 = 1

/** Finds the modern word nearest to a variant with a delete-neighbourhood index (class B). */
class NearestModernWord(private val modernCounts: Map<String, Int>) {
    private val index: Map<String, List<String>> = buildIndex()

    /** The nearest modern form of [variant], which is used [variantCount] times, or null. */
    fun find(variant: String, variantCount: Int): Proposal? {
        val near =
            deletes(variant)
                .flatMap { index[it].orEmpty() }
                .toSet()
                .filter { it != variant }
                .map { it to EditDistance.bounded(variant, it, MAX_EDIT_DISTANCE) }
                .filter { it.second <= MAX_EDIT_DISTANCE }
        val best =
            near.minWithOrNull(
                compareBy<Pair<String, Int>> { it.second }
                    .thenByDescending { modernCounts.getValue(it.first) }
                    .thenBy { it.first }
            ) ?: return null
        val tooRare =
            best.second == MAX_EDIT_DISTANCE &&
                modernCounts.getValue(best.first) < MIN_RATIO_DISTANCE_2 * variantCount
        return if (tooRare) null else Proposal(best.first, "EDIT${best.second}", emptyList())
    }

    private fun buildIndex(): Map<String, List<String>> {
        val built = HashMap<String, MutableList<String>>()
        for (word in modernCounts.keys) {
            for (key in deletes(word)) built.getOrPut(key) { ArrayList() }.add(word)
        }
        return built
    }

    private fun deletes(word: String): Set<String> {
        val all = HashSet<String>()
        all.add(word)
        var layer: Set<String> = setOf(word)
        repeat(MAX_EDIT_DISTANCE) {
            layer = layer.flatMapTo(HashSet()) { w -> w.indices.map { w.removeRange(it, it + 1) } }
            all.addAll(layer)
        }
        return all
    }
}
