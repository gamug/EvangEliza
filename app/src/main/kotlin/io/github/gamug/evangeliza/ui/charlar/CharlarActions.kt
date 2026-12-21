package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.EffortMode

/** The taps of the download card: Descargar, Reanudar and Reintentar call [onDownload]. */
class DownloadActions(
    val onDownload: () -> Unit,
    val onPause: () -> Unit,
    val onCancel: () -> Unit,
    val onDismiss: () -> Unit
) {
    companion object {
        /** Does nothing; for screens that show no download card. */
        val NONE = DownloadActions({}, {}, {}, {})
    }
}

/** The actions of the banners of a block (both receive the id of the block) and of the download card. */
class BannerActions(
    val onUseBuscar: (Int) -> Unit,
    val onRetry: (Int) -> Unit,
    val download: DownloadActions = DownloadActions.NONE
)

/** What the Charlar screen can ask for. */
class CharlarActions(
    val onDraftChange: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onSelectMode: (EffortMode) -> Unit,
    val onOpenPassage: (BuscarItem, ChatMessage.Block) -> Unit,
    val banner: BannerActions,
    /** Opens the search settings; null hides the button of the cut-off note. */
    val onOpenSearchSettings: (() -> Unit)? = null
)
