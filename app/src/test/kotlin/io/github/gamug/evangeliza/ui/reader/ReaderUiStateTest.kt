package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.ui.reader.menu.ShownMarks
import io.github.gamug.evangeliza.ui.reader.menu.chapterMarks
import io.github.gamug.evangeliza.ui.reader.menu.markChapter
import io.github.gamug.evangeliza.ui.reader.menu.verseMarks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReaderUiStateTest {
    private val loaded = ReaderUiState.Loaded(markChapter(), scrollToVerse = null, requestId = 1)
    private val annotations = chapterMarks(mapOf(1 to verseMarks(bookmarked = true)))

    @Test
    fun marksOfTheSameChapterAndVersionAreShown() {
        val shown = ShownMarks("rvg_2004", ChapterRef(1, 2), annotations)

        val state = loaded.withMarks(shown) as ReaderUiState.Loaded

        assertEquals(annotations, state.marks)
    }

    @Test
    fun marksOfAnotherChapterOrVersionAreLeftOut() {
        val other = ShownMarks("rvg_2004", ChapterRef(1, 3), annotations)
        val version = ShownMarks("rv_1909", ChapterRef(1, 2), annotations)

        assertNull((loaded.withMarks(other) as ReaderUiState.Loaded).marks)
        assertNull((loaded.withMarks(version) as ReaderUiState.Loaded).marks)
        assertNull((loaded.withMarks(null) as ReaderUiState.Loaded).marks)
    }

    @Test
    fun otherStatesStayAsTheyAre() {
        val error = ReaderUiState.Error("Libro 2", ErrorCode.DATA_DAMAGED)
        val shown = ShownMarks("rvg_2004", ChapterRef(1, 2), annotations)

        assertEquals(error, error.withMarks(shown))
        assertNotNull(ReaderUiState.Loading("Libro 2").withMarks(shown))
    }
}
