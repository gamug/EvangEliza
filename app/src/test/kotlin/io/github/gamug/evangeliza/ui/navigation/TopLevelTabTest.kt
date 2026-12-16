package io.github.gamug.evangeliza.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TopLevelTabTest {
    @Test
    fun routesAreDistinctLowercaseWords() {
        val routes = TopLevelTab.entries.map { it.route }

        assertEquals(routes.size, routes.distinct().size)
        assertTrue(routes.all { it.matches(Regex("[a-z]+")) })
    }

    @Test
    fun tabsFollowTheDesignOrder() {
        assertEquals(
            listOf(
                TopLevelTab.Leer,
                TopLevelTab.Buscar,
                TopLevelTab.Argumentar,
                TopLevelTab.Ajustes
            ),
            TopLevelTab.entries.toList()
        )
    }

    @Test
    fun startTabIsLeer() {
        assertEquals(TopLevelTab.Leer, TopLevelTab.Start)
    }

    @Test
    fun fromRouteFindsEveryTab() {
        TopLevelTab.entries.forEach { assertEquals(it, TopLevelTab.fromRoute(it.route)) }
    }

    @Test
    fun fromRouteReturnsNullForUnknownRoutes() {
        assertNull(TopLevelTab.fromRoute(null))
        assertNull(TopLevelTab.fromRoute("x"))
    }

    @Test
    fun testTagsAreDistinct() {
        val tags = TopLevelTab.entries.flatMap { listOf(it.tabTag, it.screenTag) }

        assertEquals(tags.size, tags.distinct().size)
    }
}
