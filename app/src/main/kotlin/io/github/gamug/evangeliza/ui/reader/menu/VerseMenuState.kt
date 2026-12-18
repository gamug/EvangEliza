package io.github.gamug.evangeliza.ui.reader.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.ui.reader.SelectedText
import kotlin.time.ComparableTimeMark
import kotlin.time.TimeSource

/** What the verse menu (S-08) shows now: its target and where its sheet sits. */
@Stable
internal class VerseMenuState(
    private val time: TimeSource.WithComparableMarks = TimeSource.Monotonic
) {
    var target: MenuTarget? by mutableStateOf(null)
        private set
    var stripOpen by mutableStateOf(false)

    /** The removal waiting for a confirmation (S-10); null when no dialog shows. */
    var removal: Removal? by mutableStateOf(null)

    /** The note being written or edited (S-09); null when no editor shows. */
    var editor: NoteEditorTarget? by mutableStateOf(null)

    /** The top of the sheet in the window, in pixels; null while it is not shown. */
    var sheetTopOnScreen: Float? by mutableStateOf(null)
    var sheetHeightPx by mutableIntStateOf(0)

    /** When the menu opened, to time its first frame. */
    var openedAt: ComparableTimeMark? = null
        private set
    val isOpen: Boolean get() = target != null

    /** The verse flashed after the list of bookmarks opened it. */
    val flash = FlashState()

    /**
     * Closed: opens on [verse]. Open on tapped verses: adds [verse], or removes it when it is
     * already there, and the last one removed closes the menu.
     */
    fun tapVerse(verse: Int) {
        val current = target as? MenuTarget.Verses
        if (current == null) {
            open(MenuTarget.Verses(setOf(verse)))
        } else {
            val numbers = current.numbers
            val next = if (verse in numbers) numbers - verse else numbers + verse
            if (next.isEmpty()) close() else target = MenuTarget.Verses(next)
        }
    }

    /** Opens the menu on the exact words [span] of a free selection. */
    fun openWords(span: TextSpan, picked: SelectedText) {
        open(MenuTarget.Words(span, picked))
    }

    /** Closes the menu and opens the note editor on [target]. */
    fun startEditor(target: NoteEditorTarget) {
        close()
        editor = target
    }

    /** Closes the menu: its target, its strip and any removal dialog. The editor stays. */
    fun close() {
        target = null
        stripOpen = false
        removal = null
        sheetTopOnScreen = null
        sheetHeightPx = 0
    }

    private fun open(next: MenuTarget) {
        if (target == null) openedAt = time.markNow()
        target = next
    }
}

/** The menu state of one chapter; a new [key] starts closed. */
@Composable
internal fun rememberVerseMenuState(key: Any?): VerseMenuState = remember(key) { VerseMenuState() }
