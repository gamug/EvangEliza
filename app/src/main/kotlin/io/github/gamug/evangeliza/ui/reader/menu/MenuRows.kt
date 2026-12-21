package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.NoteHeader

internal enum class MenuRowId(val tag: String) {
    COPY("copy"),
    BOOKMARK("bookmark"),
    HIGHLIGHT("highlight"),
    NOTE("note"),
    ASK("ask"),
    RELATED("related"),
    SERMON("sermon"),
    SHARE("share")
}

/** What is already applied over the verses of the target. */
internal data class AppliedMarks(
    val bookmarked: Boolean,
    val color: HighlightColor?,
    val anyHighlight: Boolean,
    val note: NoteHeader?
) {
    companion object {
        val NONE = AppliedMarks(bookmarked = false, color = null, anyHighlight = false, note = null)
    }
}

internal enum class RowSubtitle { NONE, BOOKMARKED, COLOR, HAS_NOTE, NOTE_NEEDS_RUN, LATER }

internal data class MenuRowSpec(
    val id: MenuRowId,
    val enabled: Boolean,
    val applied: Boolean,
    val subtitle: RowSubtitle
)

/**
 * The eight rows of S-08 in order: the seven actions of FR-010, then Compartir. Preguntar a la IA
 * and Buscar pasajes relacionados are disabled until they are wired; Añadir a sermón always is.
 */
internal fun menuRowSpecs(
    target: MenuTarget,
    applied: AppliedMarks,
    askWired: Boolean = false,
    relatedWired: Boolean = false
): List<MenuRowSpec> = listOf(
    MenuRowSpec(
        MenuRowId.COPY,
        enabled = true,
        applied = false,
        subtitle = RowSubtitle.NONE
    ),
    MenuRowSpec(
        MenuRowId.BOOKMARK,
        enabled = true,
        applied = applied.bookmarked,
        subtitle = if (applied.bookmarked) RowSubtitle.BOOKMARKED else RowSubtitle.NONE
    ),
    MenuRowSpec(
        MenuRowId.HIGHLIGHT,
        enabled = true,
        applied = applied.color != null,
        subtitle = if (applied.color != null) RowSubtitle.COLOR else RowSubtitle.NONE
    ),
    noteRow(target, applied),
    MenuRowSpec(MenuRowId.ASK, askWired, applied = false, subtitle = RowSubtitle.NONE),
    MenuRowSpec(MenuRowId.RELATED, relatedWired, applied = false, subtitle = RowSubtitle.NONE),
    MenuRowSpec(MenuRowId.SERMON, enabled = false, applied = false, subtitle = RowSubtitle.LATER),
    MenuRowSpec(MenuRowId.SHARE, enabled = true, applied = false, subtitle = RowSubtitle.NONE)
)

private fun noteRow(target: MenuTarget, applied: AppliedMarks): MenuRowSpec = when {
    !target.isContiguous ->
        MenuRowSpec(MenuRowId.NOTE, false, applied = false, subtitle = RowSubtitle.NOTE_NEEDS_RUN)

    applied.note != null ->
        MenuRowSpec(MenuRowId.NOTE, true, applied = true, subtitle = RowSubtitle.HAS_NOTE)

    else -> MenuRowSpec(MenuRowId.NOTE, true, applied = false, subtitle = RowSubtitle.NONE)
}
