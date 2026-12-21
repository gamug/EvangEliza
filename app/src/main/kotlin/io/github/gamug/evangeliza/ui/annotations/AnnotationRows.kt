package io.github.gamug.evangeliza.ui.annotations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.annotations.AnnotationEntry
import io.github.gamug.evangeliza.domain.annotations.AnnotationListItem
import io.github.gamug.evangeliza.domain.annotations.Snippet
import io.github.gamug.evangeliza.domain.reading.passageReference
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.sourceSerif4

private const val NOTE_LINES = 2
private const val VERSE_SP = 14
private val ROW_HEIGHT = Dp(value = 72f)
private val ICON = Dp(value = 20f)
private val INFO_ICON = Dp(value = 18f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)

/** The tag of the row of [entry]: its first verse, then the note or "b" for a bookmark alone. */
internal fun annotationRowTag(entry: AnnotationEntry): String =
    "annotation_row_${entry.verses.first}_${entry.noteId ?: "b"}"

/**
 * A row: the icons of what it holds, the reference, and the start of the note or the verse. A row
 * the version lacks says so instead.
 */
@Composable
internal fun AnnotationRow(item: AnnotationListItem, versionName: String, onClick: () -> Unit) {
    val entry = item.entry
    val name =
        item.bookName ?: stringResource(R.string.picker_unknown_book, entry.verses.first.book)
    val reference = passageReference(name, entry.verses.ref.chapter, listOf(entry.verses.numbers))
    val missing = !item.available || entry.snippet is Snippet.NotInVersion
    val description = rowDescription(entry, reference, versionName, missing)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .testTag(annotationRowTag(entry))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        RowIcons(entry)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SPACE_XS)
        ) {
            Text(
                text = reference,
                style = EvangelizaTheme.textStyles.body,
                fontWeight = FontWeight.SemiBold,
                color = EvangelizaTheme.colors.ink
            )
            RowSnippet(entry.snippet.takeUnless { missing }, versionName)
        }
    }
}

@Composable
private fun rowDescription(
    entry: AnnotationEntry,
    reference: String,
    versionName: String,
    missing: Boolean
): String {
    val note = (entry.snippet as? Snippet.NoteText)?.body.orEmpty()
    return when {
        missing -> stringResource(R.string.history_row_missing_a11y, reference, versionName)

        entry.bookmarked && entry.noteId != null ->
            stringResource(R.string.marks_row_both_a11y, reference, note)

        entry.noteId != null -> stringResource(R.string.marks_row_note_a11y, reference, note)

        else -> stringResource(R.string.marks_row_bookmark_a11y, reference)
    }
}

@Composable
private fun RowIcons(entry: AnnotationEntry) {
    val accent = EvangelizaTheme.colors.accent
    Row(horizontalArrangement = Arrangement.spacedBy(SPACE_XS)) {
        if (entry.bookmarked) {
            Icon(
                painter = painterResource(R.drawable.ic_bookmark),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(ICON)
            )
        }
        if (entry.noteId != null) {
            Icon(
                painter = painterResource(R.drawable.ic_note),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(ICON)
            )
        }
    }
}

// [snippet] is null when the version lacks the passage.
@Composable
private fun RowSnippet(snippet: Snippet?, versionName: String) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    when (snippet) {
        is Snippet.NoteText -> Text(
            text = snippet.body,
            style = styles.bodySm,
            color = colors.ink,
            maxLines = NOTE_LINES,
            overflow = TextOverflow.Ellipsis
        )

        // A fixed 14 sp: the reading size changes the reader behind the drawer, not the list.
        is Snippet.VerseText -> Text(
            text = snippet.text,
            style = styles.bodySm.copy(fontFamily = sourceSerif4, fontSize = VERSE_SP.sp),
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        else -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(INFO_ICON)
            )
            Text(
                text = stringResource(R.string.history_not_in_version, versionName),
                style = styles.bodySm,
                color = colors.muted,
                modifier = Modifier.padding(start = SPACE_SM)
            )
        }
    }
}
