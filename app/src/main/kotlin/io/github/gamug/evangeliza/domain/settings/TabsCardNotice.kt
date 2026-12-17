package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

private const val TAG = "TabsCardNotice"

/**
 * Whether the one-time S-03 card is shown. The state is kept in memory, so a failed write never
 * blocks reading: the card is shown or hidden for this session whatever the store says.
 */
class TabsCardNotice(private val settings: SettingsRepository, private val logger: AppLogger) {
    private val _visible = MutableStateFlow(false)
    val visible: StateFlow<Boolean> = _visible.asStateFlow()

    // Set once the state is known, from the store or from a call in this process.
    private var settled = false
    private var dismissed = false

    /** Reads the stored state; it runs once, and a failed read hides the card. */
    suspend fun load() {
        if (settled) return
        settled = true
        try {
            _visible.value = settings.get(SettingKeys.TabsCard) == TabsCardState.PENDING
        } catch (e: DomainException) {
            _visible.value = false
            logger.warn(TAG, "could not read the tabs card state", mapOf("code" to e.code.name), e)
        }
    }

    /** Called after a first import; a card already dismissed in this process stays hidden. */
    suspend fun markPending() {
        settled = true
        if (dismissed) return
        _visible.value = true
        write(TabsCardState.PENDING)
    }

    suspend fun dismiss() {
        settled = true
        dismissed = true
        _visible.value = false
        write(TabsCardState.DISMISSED)
    }

    private suspend fun write(state: TabsCardState) {
        try {
            // A tap is always saved, even when the view model is cleared meanwhile.
            withContext(NonCancellable) { settings.set(SettingKeys.TabsCard, state) }
        } catch (e: DomainException) {
            logger.warn(TAG, "could not save the tabs card state", mapOf("code" to e.code.name), e)
        }
    }
}
