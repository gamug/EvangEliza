package io.github.gamug.evangeliza.ui.reader.menu

import androidx.compose.material3.SnackbarDuration

/**
 * Applies [outcome] to the menu and says what to show. A stored bookmark closes the menu and says
 * so; a stored highlight closes it silently; a stored removal closes its dialog, the editor and
 * the menu; a stored note closes the editor. A failure closes the removal dialog and keeps the
 * rest as it was.
 */
internal fun VerseMenuState.onOutcome(outcome: WriteOutcome): Notice {
    if (!outcome.saved) {
        removal = null
        return Notice.FAILED
    }
    return when (val write = outcome.write) {
        is MarkWrite.AddBookmarks -> {
            close()
            if (write.ids.size == 1) Notice.SAVED_ONE else Notice.SAVED_MANY
        }

        is MarkWrite.ApplyHighlight -> {
            close()
            Notice.NONE
        }

        is MarkWrite.AddNote, is MarkWrite.EditNote -> {
            editor = null
            Notice.NOTE_SAVED
        }

        is MarkWrite.RemoveBookmarks, is MarkWrite.RemoveHighlight, is MarkWrite.RemoveNote -> {
            removal = null
            editor = null
            close()
            Notice.NONE
        }
    }
}

/** The failure notice stays until it is dismissed when TalkBack is on, and 10 s otherwise. */
internal fun failureDuration(talkBackOn: Boolean): SnackbarDuration =
    if (talkBackOn) SnackbarDuration.Indefinite else SnackbarDuration.Long
