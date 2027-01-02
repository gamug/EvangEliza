package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.domain.graph.GraphClaim
import io.github.gamug.evangeliza.domain.graph.GraphCounts
import io.github.gamug.evangeliza.domain.graph.GraphEdge
import io.github.gamug.evangeliza.domain.graph.GraphLabelMatch
import io.github.gamug.evangeliza.domain.graph.GraphNameMatch
import io.github.gamug.evangeliza.domain.graph.GraphOrdinals
import io.github.gamug.evangeliza.domain.graph.GraphPredicate
import io.github.gamug.evangeliza.domain.graph.GraphPredicate.HasSubtopic
import io.github.gamug.evangeliza.domain.graph.GraphPredicate.ParentTopic
import io.github.gamug.evangeliza.domain.graph.GraphPredicate.RelevantTo
import io.github.gamug.evangeliza.domain.graph.GraphPredicate.TopicPassage
import io.github.gamug.evangeliza.domain.graph.GraphStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The queries on a tiny invented graph. The exact parity with P is checked on the emulator
 * (`GraphParityTest`); these tests run on the JVM and pin the row order, the limits and the edge cases.
 */
@RunWith(RobolectricTestRunner::class)
class SqliteGraphStoreQueriesTest {
    @get:Rule
    val folder = TemporaryFolder()
    private lateinit var store: GraphStore

    @Before
    fun openTheInventedGraph() {
        val file = InventedGraphFile(folder.root).apply { extraSql = ROWS }.write()
        store = SqliteGraphStore.open(file)
    }

    @After
    fun closeTheStore() {
        store.close()
    }

    private fun claim(
        id: Long,
        predicate: GraphPredicate,
        subject: Long,
        obj: Long,
        passages: List<Long>
    ) = GraphClaim(id, predicate, subject, obj, passages, votes = null, score = null, source = 1)

    @Test
    fun claimsForReturnsTheClaimOfThatSubjectPredicateAndObject() {
        assertEquals(
            listOf(claim(1, TopicPassage, 1, 10, listOf(10))),
            store.claimsFor(1, TopicPassage, 10)
        )
        assertEquals(emptyList<GraphClaim>(), store.claimsFor(1, TopicPassage, 11))
    }

    @Test
    fun claimsFromIsOrderedByPredicateObjectAndIdWithTheirBacking() {
        val found = store.claimsFrom(1, listOf(RelevantTo, TopicPassage, RelevantTo))

        assertEquals(listOf(2L, 1L), found.map { it.id })
        assertEquals(listOf(11L), found[0].passages)
        assertEquals(emptyList<GraphClaim>(), store.claimsFrom(1, emptyList()))
    }

    @Test
    fun claimsFromTakesTheLimitAsItIsSoZeroIsNothingAndNegativeIsAll() {
        assertEquals(
            listOf(2L),
            store.claimsFrom(1, listOf(RelevantTo, TopicPassage), 1).map {
                it.id
            }
        )
        assertEquals(
            emptyList<Long>(),
            store.claimsFrom(1, listOf(RelevantTo, TopicPassage), 0).map {
                it.id
            }
        )
        assertEquals(
            listOf(2L, 1L),
            store.claimsFrom(1, listOf(RelevantTo, TopicPassage), -5).map {
                it.id
            }
        )
    }

    @Test
    fun claimsToNodeIsOrderedByPredicateSubjectIdAndItsLimitIsClamped() {
        val found = store.claimsToNode(11, listOf(RelevantTo))

        assertEquals(listOf(2L, 3L), found.map { it.id })
        assertEquals(listOf(10L, 11L), found[1].passages)
        assertEquals(listOf(2L), store.claimsToNode(11, listOf(RelevantTo), 0).map { it.id })
        assertEquals(emptyList<GraphClaim>(), store.claimsToNode(11, emptyList()))
    }

    @Test
    fun claimBackingIsOrderedByPassage() {
        assertEquals(listOf(10L, 11L), store.claimBacking(3))
        assertEquals(emptyList<Long>(), store.claimBacking(99))
    }

    @Test
    fun claimsToRangeRanksByScoreThenVotesWithNoneLastThenId() {
        val found = store.claimsToRange(1001001, 1002001)

        assertEquals(listOf(4L, 2L, 1L, 3L), found.map { it.id })
        assertEquals(
            listOf(1L),
            store.claimsToRange(1001001, 1001001, listOf(TopicPassage)).map {
                it.id
            }
        )
        assertEquals(
            listOf(4L),
            store.claimsToRange(1001001, 1002001, emptyList(), 1).map {
                it.id
            }
        )
    }

    @Test
    fun claimsToRangeGivesNothingForAReversedRange() {
        assertEquals(emptyList<GraphClaim>(), store.claimsToRange(1002001, 1001001))
    }

    @Test
    fun claimsToObjectCanKeepOnlyThePassagesInsideTheRange() {
        assertEquals(listOf(4L, 2L, 3L), store.claimsToObject(1001002, 1002999).map { it.id })
        assertEquals(
            listOf(4L),
            store.claimsToObject(1001002, 1002999, inside = true).map {
                it.id
            }
        )
        assertEquals(emptyList<GraphClaim>(), store.claimsToObject(5, 1))
    }

    @Test
    fun chainableIsTheFixedListOfTenOfPInCodeOrder() {
        assertEquals(
            listOf(2, 3, 4, 5, 8, 11, 12, 13, 15, 16),
            store.chainable().map { it.code }
        )
    }

    @Test
    fun neighboursIsOrderedByPredicateThenObject() {
        assertEquals(
            listOf(GraphEdge(1, HasSubtopic, 2), GraphEdge(1, ParentTopic, 3)),
            store.neighbours(1, listOf(ParentTopic, HasSubtopic))
        )
        assertEquals(emptyList<GraphEdge>(), store.neighbours(1, emptyList()))
    }

    @Test
    fun neighboursGivesEachLinkOnceEvenWhenAPredicateIsAskedTwice() {
        assertEquals(
            listOf(GraphEdge(1, HasSubtopic, 2)),
            store.neighbours(1, listOf(HasSubtopic, HasSubtopic))
        )
    }

    @Test
    fun nameMatchesFindsTheNodeAsSubjectOrAsTarget() {
        val expected = listOf(GraphNameMatch(1, 3, "exact", true, 2, 2))

        assertEquals(expected, store.nameMatches(1))
        assertEquals(expected, store.nameMatches(3))
        assertEquals(emptyList<GraphNameMatch>(), store.nameMatches(2))
    }

    @Test
    fun findLabelsRanksExactThenPrefixThenContainsThenShorterThenId() {
        assertEquals(listOf(3L, 1L, 7L), store.findLabels("a").map { it.node })
        assertEquals(listOf(GraphLabelMatch(2, "Hope", "topic")), store.findLabels("ho"))
        assertEquals(listOf(GraphLabelMatch(2, "Hope", "topic")), store.findLabels("  HOPE "))
    }

    @Test
    fun findLabelsTreatsTheWildcardsAsLiteralTextAndIgnoresAnEmptyQuery() {
        assertEquals(listOf(7L), store.findLabels("_").map { it.node })
        assertEquals(listOf(7L), store.findLabels("%").map { it.node })
        assertEquals(emptyList<GraphLabelMatch>(), store.findLabels(""))
        assertEquals(emptyList<GraphLabelMatch>(), store.findLabels(" \u00a0 "))
    }

    @Test
    fun findLabelsFiltersByKindAndCallsATermOther() {
        assertEquals(listOf(6L), store.findLabels("thing", listOf("other")).map { it.node })
        assertEquals(emptyList<GraphLabelMatch>(), store.findLabels("thing", listOf("term")))
        assertEquals(listOf(3L), store.findLabels("ann", listOf("person", "")).map { it.node })
        assertEquals(emptyList<GraphLabelMatch>(), store.findLabels("ann", listOf("Person")))
        assertEquals(listOf(3L), store.findLabels("ann", emptyList()).map { it.node })
    }

    @Test
    fun findLabelsClampsTheLimit() {
        assertEquals(1, store.findLabels("a", limit = 0).size)
        assertEquals(1, store.findLabels("a", limit = -4).size)
        assertEquals(3, store.findLabels("a", limit = 1000).size)
    }

    @Test
    fun labelIsTheFirstRowOfTheNodeAndDescribedNodeIsTheFirstTarget() {
        assertEquals("Hope", store.label(2))
        assertNull(store.label(99))
        assertEquals(3L, store.describedNode(9))
        assertNull(store.describedNode(1))
    }

    @Test
    fun countsAreCountsOnly() {
        assertEquals(GraphCounts(locations = 2, descriptions = 1), store.counts())
    }

    @Test
    fun passageQueriesReadOrdinalsAndOrderByThem() {
        assertEquals(GraphOrdinals(1001001, 1001002), store.passageRange(11))
        assertNull(store.passageRange(1))
        assertEquals(listOf(10L, 11L), store.passagesIn(1001001, 1001001, 10))
        assertEquals(listOf(11L), store.passagesIn(1001002, 1001002, 10))
        assertEquals(emptyList<Long>(), store.passagesIn(0, Long.MAX_VALUE, 0))
        assertEquals(listOf(10L, 11L, 12L), store.passagesIn(0, Long.MAX_VALUE, -1))
    }

    @Test
    fun sourceAndLocationSourceReadTheCredits() {
        assertEquals("One", store.source(1)?.name)
        assertNull(store.source(99))
        assertEquals(2L, store.locationSource(5)?.id)
        assertNull(store.locationSource(1))
    }

    @Test
    fun locationsAreOrderedByConfidenceWithNoneLast() {
        assertEquals(listOf(5L, 8L), store.locationsByTag("Tag").map { it.node })
        assertEquals(listOf(5L), store.locationsByTag("Tag", 1).map { it.node })
        assertEquals(emptyList<Long>(), store.locationsByTag("").map { it.node })
        assertEquals(1.5, store.location(5)?.latitude ?: 0.0, 0.0)
        assertNull(store.location(1))
    }

    @Test
    fun placeMatchLocationsGivesTheClaimCountTheSourceAndTheLocations() {
        val found = store.placeMatchLocations(4)

        assertEquals(2, found.claims)
        assertEquals(2L, found.source)
        assertEquals(listOf(5L, 8L), found.locations.map { it.node })
        val none = store.placeMatchLocations(1)
        assertEquals(0, none.claims)
        assertNull(none.source)
        assertEquals(emptyList<Long>(), none.locations.map { it.node })
    }

    private companion object {
        val ROWS =
            listOf(
                "INSERT INTO source VALUES (1, 'https://example.org/s/one', 'One', 'Licence', 'Credit', NULL)",
                "INSERT INTO source VALUES (2, 'https://example.org/s/two', 'Two', 'Licence', 'Credit', 'u')",
                "INSERT INTO node VALUES (1, 'topic', 'Faith')",
                "INSERT INTO node VALUES (2, 'topic', 'Hope')",
                "INSERT INTO node VALUES (3, 'person', 'Ann')",
                "INSERT INTO node VALUES (4, 'place', 'Spot')",
                "INSERT INTO node VALUES (5, 'location', 'SpotOne')",
                "INSERT INTO node VALUES (6, 'term', 'Thing')",
                "INSERT INTO node VALUES (7, 'topic', 'Half')",
                "INSERT INTO node VALUES (8, 'location', 'SpotTwo')",
                "INSERT INTO node VALUES (9, 'description', 'Ann/Brief')",
                "INSERT INTO passage VALUES (10, 1001001, 1001001)",
                "INSERT INTO passage VALUES (11, 1001001, 1001002)",
                "INSERT INTO passage VALUES (12, 1002001, 1002999)",
                "INSERT INTO label VALUES (1, 'Faith', 'faith')",
                "INSERT INTO label VALUES (2, 'Hope', 'hope')",
                "INSERT INTO label VALUES (2, 'Hopeful', 'hopeful')",
                "INSERT INTO label VALUES (3, 'Ann', 'ann')",
                "INSERT INTO label VALUES (6, 'Thing', 'thing')",
                "INSERT INTO label VALUES (7, 'Half_%', 'half_%')",
                "INSERT INTO claim VALUES (1, 17, 1, 10, NULL, NULL, 1)",
                "INSERT INTO claim VALUES (2, 14, 1, 11, 5, 2.5, 1)",
                "INSERT INTO claim VALUES (3, 14, 2, 11, NULL, NULL, 1)",
                "INSERT INTO claim VALUES (4, 14, 2, 12, 9, 9.5, 2)",
                "INSERT INTO backing VALUES (1, 10)",
                "INSERT INTO backing VALUES (2, 11)",
                "INSERT INTO backing VALUES (3, 11)",
                "INSERT INTO backing VALUES (3, 10)",
                "INSERT INTO backing VALUES (4, 12)",
                "INSERT INTO edge VALUES (1, 8, 2)",
                "INSERT INTO edge VALUES (1, 12, 3)",
                "INSERT INTO name_match VALUES (1, 3, 'exact', 1, 2, 2)",
                "INSERT INTO location VALUES (5, 1.5, 2.5, 0.5, 'Tag', 2)",
                "INSERT INTO location VALUES (8, 3.5, 4.5, NULL, 'Tag', 1)",
                "INSERT INTO place_match VALUES (4, 2, 2)",
                "INSERT INTO place_match_location VALUES (4, 5)",
                "INSERT INTO place_match_location VALUES (4, 8)",
                "INSERT INTO describes VALUES (9, 3)"
            )
    }
}
