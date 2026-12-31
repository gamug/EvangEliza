package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.bible.BundledVersions
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Domain layer: one query encoder for the whole process and one index for the active version. A change of version
 * reloads only the index. Every failure becomes [SearchEngineState.Unavailable]; nothing here throws, and nothing
 * logged holds a query, a verse or a file path.
 */
class DefaultSemanticSearch(
    private val loaders: SearchLoaders,
    private val activeVersion: ActiveVersion,
    private val scope: CoroutineScope,
    logger: AppLogger
) : SemanticSearch {
    private val mutableState = MutableStateFlow<SearchEngineState>(SearchEngineState.Idle)
    override val state: StateFlow<SearchEngineState> = mutableState.asStateFlow()

    private val report = LoadReporter(logger)
    private val loading = Mutex()
    private val started = AtomicBoolean(false)
    private var encoder: QueryEncoder? = null

    override fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch { reload() }
        scope.launch { activeVersion.changes.collect { code -> reload(code) } }
    }

    override suspend fun repair(versionCode: String) {
        loading.withLock {
            val current = mutableState.value
            val fixable = current is SearchEngineState.Unavailable &&
                current.reason != UnavailableReason.INDEX_NOT_INSTALLED
            if (fixable) loadFor(versionCode, repair = true)
        }
    }

    override suspend fun awaitEngine(versionCode: String): SearchEngineState = loading.withLock {
        val current = mutableState.value
        if (current is SearchEngineState.Ready && current.engine.versionCode == versionCode) {
            current
        } else {
            loadFor(versionCode)
        }
    }

    // Only the active version goes to [state]; another version is loaded for the caller alone.
    private suspend fun loadFor(versionCode: String, repair: Boolean = false): SearchEngineState {
        val publish = versionCode == activeCode()
        val earlier = mutableState.value
        if (publish) mutableState.value = SearchEngineState.Loading
        val result = try {
            loadEngine(versionCode, repair)
        } catch (cancelled: CancellationException) {
            // A new chat cancels a waiting question: the state goes back, so the next tap can still repair.
            if (publish) mutableState.value = earlier
            throw cancelled
        }
        if (publish) mutableState.value = result
        return result
    }

    private suspend fun reload(code: String? = null) = loading.withLock {
        mutableState.value = SearchEngineState.Loading
        mutableState.value = loadEngine(code ?: activeCode(), repair = false)
    }

    private suspend fun activeCode(): String =
        activeVersion.current() ?: BundledVersions.all.first().code

    private suspend fun loadEngine(versionCode: String, repair: Boolean): SearchEngineState {
        // The installer copies every bundled file at once, so only the part that failed asks for a repair.
        val indexFailed = encoder != null
        return when (val model = loadEncoder(repair && !indexFailed)) {
            is LoadOutcome.Failed -> report.unavailable(model)
            is LoadOutcome.Loaded -> ready(versionCode, model.value, repair && indexFailed)
        }
    }

    private suspend fun ready(
        versionCode: String,
        queryEncoder: QueryEncoder,
        repair: Boolean
    ): SearchEngineState =
        when (val index = report.guarded { loaders.index.load(versionCode, repair) }) {
            is LoadOutcome.Failed -> report.unavailable(index)

            is LoadOutcome.Loaded ->
                SearchEngineState.Ready(SemanticEngine(versionCode, queryEncoder, index.value))
        }

    private suspend fun loadEncoder(repair: Boolean): LoadOutcome<QueryEncoder> {
        encoder?.takeIf { !repair }?.let { return LoadOutcome.Loaded(it) }
        encoder?.closeQuietly()
        encoder = null
        val outcome = report.guarded { loaders.model.load(repair) }
        if (outcome is LoadOutcome.Loaded) encoder = outcome.value
        return outcome
    }
}
