package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.charlar.Citation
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

/**
 * The taps of the sheets over the chat: [onOpenAnswer] opens the sheet of the answer of a block, [onOpenVerse] is
 * "Abrir capítulo" of the preview, [onShare] sends the copied text to the share menu and [onClose] closes the sheet.
 */
class SheetActions(
    val onOpenAnswer: (ChatMessage.Block) -> Unit = {},
    val onOpenVerse: (VerseId, ChatMessage.Block) -> Unit = { _, _ -> },
    val onShare: (String) -> Unit = {},
    val onClose: () -> Unit = {}
)

/**
 * The taps of the notices: [onAcknowledge] is "Entendido" of the notice before the first AI question, [onRetryFailure]
 * is "Reintentar" of "No se pudo guardar" and [onDismissFailure] is that notice going away without a tap.
 */
class NoticeActions(
    val onAcknowledge: () -> Unit = {},
    val onRetryFailure: () -> Unit = {},
    val onDismissFailure: () -> Unit = {}
)

/**
 * The actions of the banners of a block (both receive the id of the block), of the download card, of the notices and
 * of the answer: [onOpenCitation] is a tap on a verified chip (it opens the preview), [notice] holds the taps of the
 * notices and [sheet] holds the taps of the sheets.
 */
class BannerActions(
    val onUseBuscar: (Int) -> Unit,
    val onRetry: (Int) -> Unit,
    val download: DownloadActions = DownloadActions.NONE,
    val onOpenCitation: (Citation, ChatMessage.Block) -> Unit = { _, _ -> },
    val notice: NoticeActions = NoticeActions(),
    val sheet: SheetActions = SheetActions()
)

/**
 * The ways to the settings: [onOpenSearch] opens the search settings (null hides the button of the cut-off note)
 * and [onOpenAi] opens the AI settings, with the rejected key shown. [onOpenDrawer] opens the drawer of the saved
 * chats; null hides the menu button of the top bar.
 */
class SettingsActions(
    val onOpenSearch: (() -> Unit)? = null,
    val onOpenAi: () -> Unit = {},
    val onOpenDrawer: (() -> Unit)? = null
)

/** What the Charlar screen can ask for. */
class CharlarActions(
    val onDraftChange: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onSelectMode: (EffortMode) -> Unit,
    val onOpenPassage: (BuscarItem, ChatMessage.Block) -> Unit,
    val banner: BannerActions,
    val settings: SettingsActions = SettingsActions()
)
