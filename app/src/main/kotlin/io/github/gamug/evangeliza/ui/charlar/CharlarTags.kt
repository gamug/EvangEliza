package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.core.bible.VerseId

/** Test tags of the Charlar screen. */
object CharlarTags {
    const val FIELD = "charlar_field"
    const val SEND = "charlar_send"
    const val MODE_BUTTON = "charlar_mode_button"
    const val MODE_MENU = "charlar_mode_menu"
    const val MODE_BUSCAR = "charlar_mode_buscar"
    const val MODE_DETALLE = "charlar_mode_detalle"
    const val MODE_PROFUNDO = "charlar_mode_profundo"
    const val LOG = "charlar_log"
    const val BUBBLE = "charlar_bubble"
    const val RESULTS = "charlar_results"
    const val CUT_OFF = "charlar_cut_off"
    const val CUT_OFF_SETTINGS = "charlar_cut_off_settings"
    const val SKELETON = "charlar_skeleton"
    const val NO_RESULTS = "charlar_no_results"
    const val TOO_MANY = "charlar_too_many"
    const val FAILED = "charlar_failed"
    const val FAILED_RETRY = "charlar_failed_retry"
    const val UNAVAILABLE = "charlar_unavailable"
    const val USE_BUSCAR = "charlar_use_buscar"
    const val UNAVAILABLE_RETRY = "charlar_unavailable_retry"
    const val EMPTY = "charlar_empty"
    const val ANNOUNCEMENT = "charlar_announcement"
    const val DOWNLOAD_CARD = "charlar_download_card"
    const val DOWNLOAD_BAR = "charlar_download_bar"
    const val DOWNLOAD_STATUS = "charlar_download_status"

    /** Descargar, Pausar, Reanudar or Reintentar: the first button of the card. */
    const val DOWNLOAD_PRIMARY = "charlar_download_primary"
    const val DOWNLOAD_CANCEL = "charlar_download_cancel"
    const val DOWNLOAD_CLOSE = "charlar_download_close"

    /** The text of the card of [id]. */
    fun card(id: VerseId): String = "charlar_card_${id.book}_${id.chapter}_${id.verse}"

    /** The "Abrir capítulo" button of the card of [id]. */
    fun open(id: VerseId): String = "charlar_open_${id.book}_${id.chapter}_${id.verse}"
}
