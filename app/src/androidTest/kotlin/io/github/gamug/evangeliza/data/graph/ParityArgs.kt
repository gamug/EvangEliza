package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.domain.graph.GraphPredicate
import java.math.BigInteger
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** What a handler returns: the two sides to compare, and how many dropped rows were left out of [expected]
 * and how many licence texts were put in the words that TASK-134 approved. */
internal class Outcome(
    val actual: Any?,
    val expected: Any?,
    val dropped: Int = 0,
    val reworded: Int = 0
)

/**
 * The arguments of one recorded call, turned into what the typed API takes. An argument that the typed API cannot
 * express throws [SkipCase], so the case is skipped and counted, never silently changed.
 */
internal class ParityArgs(private val args: JsonObject, private val ids: ParityIds) {
    /** The id of the node, passage, claim or description that the IRI names. */
    fun node(name: String): Long = ids.node(string(name))

    fun claim(name: String): Long = ids.claim(string(name))

    fun string(name: String): String = args.getValue(name).jsonPrimitive.content

    /** A text argument. P turns `None` into the text "None" with `str()`, and so does this. */
    fun text(name: String): String {
        val value = args.getValue(name)
        return if (value is JsonNull) "None" else value.jsonPrimitive.content
    }

    /** The predicate; `None` asks P for the name-match claims, which are in another table. */
    fun predicate(name: String): GraphPredicate {
        val value = args.getValue(name)
        if (value is JsonNull) throw SkipCase(SkipReason.NAME_MATCH_CLAIMS)
        return ids.predicate(value.jsonPrimitive.content)
    }

    /** The predicates of a list argument, or null when the call does not give it. */
    fun predicates(name: String): List<GraphPredicate>? = args[name]?.let { list ->
        (list as JsonArray).map { ids.predicate(it.jsonPrimitive.content) }
    }

    /** The kinds: a list, or a single text as P also takes it; null when the call does not give it. */
    fun kinds(name: String): List<String>? = when (val value = args[name]) {
        null -> null
        is JsonArray -> value.map { it.jsonPrimitive.content }
        else -> listOf(value.jsonPrimitive.content)
    }

    /** An ordinal that P does not clamp (`passages_in`); one outside the range of `Long` cannot be passed. */
    fun ordinal(name: String): Long = (args.getValue(name) as? JsonPrimitive)?.longOrNull
        ?: throw SkipCase(SkipReason.ORDINAL_NOT_A_LONG)

    /** An ordinal that P clamps to 64 bits (`claims_to_range`, `claims_to_object`), as P's `_whole` does. */
    fun clampedOrdinal(name: String): Long {
        val number = (args.getValue(name) as? JsonPrimitive)?.content?.toBigIntegerOrNull()
            ?: throw SkipCase(SkipReason.ORDINAL_NOT_A_LONG)
        return number.max(
            BigInteger.valueOf(Long.MIN_VALUE)
        ).min(BigInteger.valueOf(Long.MAX_VALUE)).toLong()
    }

    /** The limit of the call, or [default] when the call does not give one. */
    fun limit(default: Int): Int {
        val value = args["limit"] ?: return default
        val number = (value as? JsonPrimitive)?.longOrNull
        if (number == null ||
            number !in Int.MIN_VALUE..Int.MAX_VALUE
        ) {
            throw SkipCase(SkipReason.LIMIT_NOT_AN_INT)
        }
        return number.toInt()
    }

    fun flag(name: String): Boolean = args[name]?.jsonPrimitive?.booleanOrNull ?: false
}

/** The handler of one method: it makes the call on the store and gives both sides to compare. */
internal typealias ParityHandler = (ParityArgs, JsonElement) -> Outcome
