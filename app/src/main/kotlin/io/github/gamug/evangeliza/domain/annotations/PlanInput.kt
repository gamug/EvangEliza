package io.github.gamug.evangeliza.domain.annotations

/**
 * Domain layer: what a highlight plan is made from. [here] maps the verse numbers of the open
 * chapter to their text; [others] holds the same for other versions; [existing] are the stored
 * highlights of the chapter.
 */
data class PlanInput(
    val here: Map<Int, String>,
    val others: Map<String, Map<Int, String>>,
    val existing: List<StoredHighlight>,
    val now: Long
)
