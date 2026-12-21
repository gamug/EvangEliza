package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.download.VectorDownloads
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

private data class Followed(val code: String, val name: String)

/** The download card of the version being read: follows its [VectorDownloads] state and forwards the taps. */
internal class DownloadCardModel(private val downloads: VectorDownloads, scope: CoroutineScope) {
    private val followed = MutableStateFlow<Followed?>(null)
    private val _card = MutableStateFlow<DownloadCard?>(null)
    private val _announcements = Channel<DownloadAnnouncement>(Channel.BUFFERED)

    /** The card to show, or null when there is none. */
    val card: StateFlow<DownloadCard?> = _card.asStateFlow()

    /** What to read aloud, once each. */
    val announcements: Flow<DownloadAnnouncement> = _announcements.receiveAsFlow()

    init {
        scope.launch {
            followed.filterNotNull().collectLatest { version ->
                _card.value = null
                downloads.state(version.code).collect { state ->
                    val next = state.toCard(version.name, _card.value)
                    announcementFor(_card.value, next)?.let(_announcements::trySend)
                    _card.value = next
                }
            }
        }
    }

    /** Follows the version [versionCode]; the card of the version before is dropped. */
    fun follow(versionCode: String, versionName: String) {
        followed.value = Followed(versionCode, versionName)
    }

    /** Descargar, Reanudar and Reintentar; when the download cannot start nothing changes. */
    fun download() {
        val code = followed.value?.code ?: return
        downloads.start(code)
    }

    fun pause() {
        val code = followed.value?.code ?: return
        downloads.pause(code)
    }

    fun cancel() {
        val code = followed.value?.code ?: return
        downloads.cancel(code)
    }

    /** Closes the "lista" card; any other card stays. */
    fun dismiss() {
        if (_card.value is DownloadCard.Done) _card.value = null
    }
}
