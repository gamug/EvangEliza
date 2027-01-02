package io.github.gamug.evangeliza.domain.graph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The codes of adr-026, point 2: 1 alignsTo ... 17 topicPassage, in the order of the names. */
class GraphPredicateTest {
    @Test
    fun eachPredicateHasTheCodeThatTheAdrGivesItsName() {
        val adr =
            listOf(
                "alignsTo", "ancestorOf", "childOf", "crossReference", "descendantOf",
                "hasForm", "hasLocation", "hasSubtopic", "memberOfTribe", "occursIn", "parentOf",
                "parentTopic", "partnerOf", "relevantTo", "seeAlso", "siblingOf", "topicPassage"
            )

        val found = GraphPredicate.entries.map {
            it.name.replaceFirstChar(Char::lowercase) to
                it.code
        }

        assertEquals(adr.mapIndexed { index, name -> name to index + 1 }, found)
        assertEquals(adr.sorted(), adr)
    }

    @Test
    fun aCodeFindsItsPredicateAndAnUnknownCodeFindsNone() {
        assertEquals(GraphPredicate.AlignsTo, GraphPredicate.fromCode(1))
        assertEquals(GraphPredicate.TopicPassage, GraphPredicate.fromCode(17))
        assertNull(GraphPredicate.fromCode(0))
        assertNull(GraphPredicate.fromCode(18))
        assertNull(GraphPredicate.fromCode(-1))
    }
}
