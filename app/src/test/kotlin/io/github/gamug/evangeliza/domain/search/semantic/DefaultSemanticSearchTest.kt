package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.core.index.IndexRejection
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

// runCurrent, not advanceUntilIdle: the engine runs in backgroundScope, which advanceUntilIdle does not wait for.
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultSemanticSearchTest {
    private val model = FakeModelLoader()
    private val index = FakeIndexLoader()
    private val logger = RecordingAppLogger()
    private val active = ActiveVersion(FakeSettingsRepository(), logger)

    private fun TestScope.search() =
        DefaultSemanticSearch(SearchLoaders(model, index), active, backgroundScope, logger)

    private fun ready(search: SemanticSearch) = search.state.value as SearchEngineState.Ready

    @Test
    fun movesFromIdleThroughLoadingToReady() = runTest {
        val gate = CompletableDeferred<Unit>()
        model.gate = gate
        val search = search()
        assertEquals(SearchEngineState.Idle, search.state.value)

        search.start()
        runCurrent()
        assertEquals(SearchEngineState.Loading, search.state.value)

        gate.complete(Unit)
        runCurrent()
        assertEquals("rvg_2004", ready(search).engine.versionCode)
        assertEquals(listOf("rvg_2004" to false), index.calls)
    }

    @Test
    fun loadsTheChosenVersion() = runTest {
        active.select("rv_1909")
        val search = search()

        search.start()
        runCurrent()

        assertEquals("rv_1909", ready(search).engine.versionCode)
    }

    @Test
    fun startIsIdempotent() = runTest {
        val search = search()

        search.start()
        search.start()
        runCurrent()
        search.start()
        runCurrent()

        assertEquals(listOf(false), model.repairs)
        assertEquals(1, index.calls.size)
    }

    @Test
    fun aMissingModelMakesItUnavailableWithoutTouchingTheIndex() = runTest {
        model.failure = LoadOutcome.Failed(UnavailableReason.MODEL_MISSING)
        val search = search()

        search.start()
        runCurrent()

        assertEquals(
            SearchEngineState.Unavailable(UnavailableReason.MODEL_MISSING),
            search.state.value
        )
        assertTrue(index.calls.isEmpty())
    }

    @Test
    fun aRejectedIndexKeepsItsReason() = runTest {
        index.failure = LoadOutcome.Failed(
            UnavailableReason.INDEX_REJECTED,
            IndexRejection.MODEL_MISMATCH
        )
        val search = search()

        search.start()
        runCurrent()

        assertEquals(
            SearchEngineState.Unavailable(
                UnavailableReason.INDEX_REJECTED,
                IndexRejection.MODEL_MISMATCH
            ),
            search.state.value
        )
    }

    @Test
    fun theUnavailableLogHoldsReasonsOnly() = runTest {
        index.failure = LoadOutcome.Failed(
            UnavailableReason.INDEX_REJECTED,
            IndexRejection.BAD_MAGIC
        )
        val search = search()
        search.start()
        runCurrent()

        val call = logger.calls.single { it.message == "semantic search unavailable" }

        assertEquals(LogLevel.WARN, call.level)
        assertEquals(mapOf("reason" to "INDEX_REJECTED", "rejection" to "BAD_MAGIC"), call.fields)
    }

    @Test
    fun aLoaderThatThrowsBecomesUnknownAndLogsOnlyTheErrorClass() = runTest {
        model.crash = IllegalStateException("path /data/user/0/secret")
        val search = search()

        search.start()
        runCurrent()

        assertEquals(
            SearchEngineState.Unavailable(UnavailableReason.UNKNOWN),
            search.state.value
        )
        val logged = logger.calls.joinToString { it.toString() }
        assertTrue(logged.contains("IllegalStateException"))
        assertFalse(logged.contains("secret"))
    }

    private fun TestScope.failedAtStart(failure: LoadOutcome.Failed): SemanticSearch {
        val search = search()
        failWith(failure)
        search.start()
        runCurrent()
        return search
    }

    private fun failWith(failure: LoadOutcome.Failed) {
        if (failure.reason.name.startsWith("INDEX")) {
            index.failure = failure
        } else {
            model.failure = failure
        }
    }

    private fun clearFailures() {
        model.failure = null
        index.failure = null
    }

    @Test
    fun aRepairIsSeenByTheNextAwaitEngine() = runTest {
        val search = failedAtStart(LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED))
        clearFailures()

        search.repair("rvg_2004")
        val fixed = search.awaitEngine("rvg_2004")

        assertTrue(fixed is SearchEngineState.Ready)
        assertEquals(listOf(false, true), model.repairs)
    }

    @Test
    fun repairAfterAModelFailureRepairsOnlyTheModel() = runTest {
        val search = failedAtStart(LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED))
        clearFailures()

        search.repair("rvg_2004")

        assertEquals(listOf(false, true), model.repairs)
        assertEquals(listOf("rvg_2004" to false), index.calls)
        assertTrue(search.state.value is SearchEngineState.Ready)
    }

    @Test
    fun repairAfterAnIndexFailureRepairsOnlyTheIndex() = runTest {
        val search = failedAtStart(LoadOutcome.Failed(UnavailableReason.INDEX_MISSING))
        val encoder = model.encoders.single()
        clearFailures()

        search.repair("rvg_2004")

        assertEquals(listOf(false), model.repairs)
        assertFalse(encoder.closed)
        assertEquals(listOf("rvg_2004" to false, "rvg_2004" to true), index.calls)
        assertTrue(search.state.value is SearchEngineState.Ready)
    }

    @Test
    fun repairDoesNothingWhenSearchIsReady() = runTest {
        val search = search()
        search.start()
        runCurrent()

        search.repair("rvg_2004")

        assertEquals(listOf(false), model.repairs)
        assertEquals(1, index.calls.size)
    }

    @Test
    fun repairDoesNothingWhenTheIndexIsNotInstalled() = runTest {
        val search = failedAtStart(LoadOutcome.Failed(UnavailableReason.INDEX_NOT_INSTALLED))

        search.repair("rvg_2004")

        assertEquals(listOf(false), model.repairs)
        assertEquals(1, index.calls.size)
    }

    @Test
    fun everyOtherReasonIsRepaired() = runTest {
        for (reason in UnavailableReason.entries - UnavailableReason.INDEX_NOT_INSTALLED) {
            val search = failedAtStart(LoadOutcome.Failed(reason))
            clearFailures()
            val loads = model.repairs.size + index.calls.size

            search.repair("rvg_2004")

            assertTrue("$reason was not repaired", model.repairs.size + index.calls.size > loads)
            assertTrue("$reason left no engine", search.state.value is SearchEngineState.Ready)
        }
    }

    @Test
    fun awaitEngineDuringARepairWaitsForItsResult() = runTest {
        val search = failedAtStart(LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED))
        clearFailures()
        val gate = CompletableDeferred<Unit>()
        model.gate = gate
        backgroundScope.launch { search.repair("rvg_2004") }
        runCurrent()
        val waiting = backgroundScope.async { search.awaitEngine("rvg_2004") }
        runCurrent()
        assertFalse(waiting.isCompleted)

        gate.complete(Unit)
        runCurrent()

        assertTrue(waiting.await() is SearchEngineState.Ready)
        assertEquals(listOf(false, true), model.repairs)
    }

    @Test
    fun aCancelledRepairLeavesTheEarlierFailureSoTheNextTapRepairs() = runTest {
        val search = failedAtStart(LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED))
        val earlier = search.state.value
        model.gate = CompletableDeferred()
        val cancelled = backgroundScope.launch { search.repair("rvg_2004") }
        runCurrent()
        assertEquals(SearchEngineState.Loading, search.state.value)

        cancelled.cancel()
        runCurrent()

        assertEquals(earlier, search.state.value)
        model.gate = null
        clearFailures()
        search.repair("rvg_2004")
        assertTrue(search.state.value is SearchEngineState.Ready)
    }

    @Test
    fun aRepairThatFailsKeepsTheNewReason() = runTest {
        val search = failedAtStart(LoadOutcome.Failed(UnavailableReason.MODEL_DAMAGED))
        model.failure = LoadOutcome.Failed(UnavailableReason.STORAGE_FULL)

        search.repair("rvg_2004")

        assertEquals(
            SearchEngineState.Unavailable(UnavailableReason.STORAGE_FULL),
            search.state.value
        )
    }

    @Test
    fun aRepairThatLeavesTheIndexToDownloadIsFixedByTheNextAwaitEngine() = runTest {
        val search = failedAtStart(LoadOutcome.Failed(UnavailableReason.INDEX_REJECTED))
        index.failure = LoadOutcome.Failed(UnavailableReason.INDEX_NOT_INSTALLED)
        search.repair("rvg_2004")
        index.failure = null

        val after = search.awaitEngine("rvg_2004")

        assertTrue(after is SearchEngineState.Ready)
    }

    @Test
    fun aVersionChangeReloadsOnlyTheIndex() = runTest {
        val search = search()
        search.start()
        runCurrent()
        val first = ready(search).engine

        active.select("rv_1909")
        runCurrent()

        assertEquals(listOf(false), model.repairs)
        assertEquals(listOf("rvg_2004" to false, "rv_1909" to false), index.calls)
        assertEquals("rv_1909", ready(search).engine.versionCode)
        assertFalse(model.encoders.single().closed)
        assertEquals("rvg_2004", first.versionCode)
    }

    @Test
    fun awaitEngineForAnotherVersionLeavesTheStateAlone() = runTest {
        val search = search()
        search.start()
        runCurrent()
        val current = search.state.value

        val other = search.awaitEngine("rv_1858")

        assertEquals("rv_1858", (other as SearchEngineState.Ready).engine.versionCode)
        assertSame(current, search.state.value)
        assertEquals(1, model.repairs.size)
    }

    @Test
    fun awaitEngineForTheLoadedVersionDoesNotLoadAgain() = runTest {
        val search = search()
        search.start()
        runCurrent()

        val result = search.awaitEngine("rvg_2004")

        assertSame(search.state.value, result)
        assertEquals(1, index.calls.size)
    }

    @Test
    fun awaitEngineReportsUnavailableWhenNothingLoads() = runTest {
        model.failure = LoadOutcome.Failed(UnavailableReason.MODEL_MISSING)
        val search = search()

        val result = search.awaitEngine("rvg_2004")

        assertEquals(SearchEngineState.Unavailable(UnavailableReason.MODEL_MISSING), result)
        assertEquals(result, search.state.value)
    }

    @Test
    fun aVersionDownloadedAfterwardsIsFoundByTheNextAwaitEngine() = runTest {
        index.failure = LoadOutcome.Failed(UnavailableReason.INDEX_NOT_INSTALLED)
        val search = search()

        val before = search.awaitEngine("rv_1909")
        index.failure = null
        val after = search.awaitEngine("rv_1909")

        assertEquals(SearchEngineState.Unavailable(UnavailableReason.INDEX_NOT_INSTALLED), before)
        assertEquals("rv_1909", (after as SearchEngineState.Ready).engine.versionCode)
    }
}
