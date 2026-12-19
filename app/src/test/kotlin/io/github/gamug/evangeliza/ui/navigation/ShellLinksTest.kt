package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.runtime.saveable.SaverScope
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val Link = PassageLink(PassageTarget(book = 43, chapter = 3, verse = 16), flash = true)
private val Arrival = CharlarArrival(EffortMode.BUSCAR, "palabras inventadas")
private val AllowAll = SaverScope { true }

class ShellLinksTest {
    private val links = ShellLinks()

    @Test
    fun startsWithNothingWaitingAndNoOrigin() {
        assertNull(links.passage.value)
        assertNull(links.arrival.value)
        assertNull(links.origin)
    }

    @Test
    fun aPassageWaitsUntilItIsConsumed() {
        links.openPassage(Link)
        assertEquals(Link, links.passage.value)

        links.consumePassage()
        assertNull(links.passage.value)
    }

    @Test
    fun anArrivalWaitsUntilItIsConsumed() {
        links.arrive(Arrival)
        assertEquals(Arrival, links.arrival.value)

        links.consumeArrival()
        assertNull(links.arrival.value)
    }

    @Test
    fun theOriginRoundTripsThroughTheSaver() {
        links.origin = TopLevelTab.Argumentar

        val saved = with(ShellLinks.Saver) { AllowAll.save(links) }
        val restored = ShellLinks.Saver.restore(checkNotNull(saved))

        assertEquals(TopLevelTab.Argumentar, restored?.origin)
    }

    @Test
    fun noOriginRoundTripsAsNoOrigin() {
        val saved = with(ShellLinks.Saver) { AllowAll.save(links) }
        val restored = ShellLinks.Saver.restore(checkNotNull(saved))

        assertNull(restored?.origin)
    }

    @Test
    fun aRestoredShellHasNoWaitingRequests() {
        links.openPassage(Link)
        links.arrive(Arrival)
        links.origin = TopLevelTab.Argumentar

        val saved = with(ShellLinks.Saver) { AllowAll.save(links) }
        val restored = checkNotNull(ShellLinks.Saver.restore(checkNotNull(saved)))

        assertNull(restored.passage.value)
        assertNull(restored.arrival.value)
    }
}
