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
    const val FAILURE = "charlar_failure"
    const val FAILURE_RETRY = "charlar_failure_retry"
    const val FAILURE_SEARCH_OFFLINE = "charlar_failure_search_offline"
    const val FAILURE_AI_SETTINGS = "charlar_failure_ai_settings"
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
    const val NOTICE = "charlar_notice"
    const val NOTICE_OK = "charlar_notice_ok"

    /** The line of the phase of Buscar en detalle. */
    const val STATUS = "charlar_status"
    const val ANSWER = "charlar_answer"
    const val TRADITIONS = "charlar_traditions"
    const val DROPPED = "charlar_dropped"
    const val DROPPED_TOGGLE = "charlar_dropped_toggle"
    const val DROPPED_MORE = "charlar_dropped_more"
    const val TRUNCATED = "charlar_truncated"
    const val NO_VERSES = "charlar_no_verses"

    /** The "Acciones de la respuesta" button at the end of an answer. */
    const val ANSWER_ACTIONS = "charlar_answer_actions"
    const val PREVIEW = "charlar_preview"
    const val PREVIEW_CLOSE = "charlar_preview_close"
    const val PREVIEW_TEXT = "charlar_preview_text"
    const val PREVIEW_OPEN = "charlar_preview_open"
    const val ANSWER_SHEET = "charlar_answer_sheet"
    const val ANSWER_SHEET_CLOSE = "charlar_answer_sheet_close"
    const val ANSWER_SHEET_QUESTION = "charlar_answer_sheet_question"
    const val ANSWER_SHEET_COPY = "charlar_answer_sheet_copy"
    const val ANSWER_SHEET_SHARE = "charlar_answer_sheet_share"

    /** The text of the card of [id]. */
    fun card(id: VerseId): String = "charlar_card_${id.book}_${id.chapter}_${id.verse}"

    /** The chip of the citation that starts at [first]; the same verse can start two citations. */
    fun citation(first: VerseId): String =
        "charlar_citation_${first.book}_${first.chapter}_${first.verse}"

    /** The quote that starts at [first]; the same verse can start two quotes. */
    fun quote(first: VerseId): String =
        "charlar_quote_${first.book}_${first.chapter}_${first.verse}"

    /** The "Abrir capítulo" button of the card of [id]. */
    fun open(id: VerseId): String = "charlar_open_${id.book}_${id.chapter}_${id.verse}"
}
