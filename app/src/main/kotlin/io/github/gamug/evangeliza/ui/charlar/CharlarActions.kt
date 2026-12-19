package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.EffortMode

/** The two actions of the banners of a block; both receive the id of the block. */
class BannerActions(val onUseBuscar: (Int) -> Unit, val onRetry: (Int) -> Unit)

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
