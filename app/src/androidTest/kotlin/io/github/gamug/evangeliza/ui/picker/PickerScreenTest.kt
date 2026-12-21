package io.github.gamug.evangeliza.ui.picker

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PickerScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val genesis = bookInfo(1, chapterCount = 50, name = "Génesis")
    private val john = bookInfo(43, chapterCount = 21, name = "Juan")
    private val matthew = bookInfo(40, chapterCount = 28, name = "Mateo")
    private val oneChapter = bookInfo(31, chapterCount = 1, name = "Abdías")

    private val books = PickerUiState(
        versionName = "Reina Valera Gómez 2004",
        currentBook = 1,
        books = listOf(genesis, john),
        loading = false
    )

    @Test
    fun showsBothTestamentsAndMarksTheBookBeingRead() {
        show(books)

        listOf("Elegir libro", "Antiguo Testamento", "Nuevo Testamento", "Juan").forEach {
            composeRule.onNodeWithText(it).assertIsDisplayed()
        }
        composeRule.onNodeWithContentDescription("Génesis, lectura actual").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pasos").assertExists()
        composeRule.onNodeWithContentDescription("Cerrar el selector").assertIsDisplayed()
    }

    @Test
    fun aNewTestamentVersionSaysSo() {
        show(
            books.copy(
                versionName = "Reina Valera 1858",
                currentBook = 40,
                ntOnlyNote = true,
                books = listOf(matthew)
            )
        )

        composeRule.onNodeWithText("Reina Valera 1858 contiene solo el Nuevo Testamento.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Antiguo Testamento").assertDoesNotExist()
    }

    @Test
    fun theMissingBookMessageIsExact() {
        show(
            books.copy(
                versionName = "Reina Valera 1858",
                books = listOf(matthew),
                banner = PickerBanner.BookMissing(
                    "Reina Valera 1858",
                    "Salmos",
                    19,
                    23,
                    "Mateo 1"
                )
            )
        )

        composeRule.onNodeWithText("Este pasaje no está en Reina Valera 1858").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Salmos 23 no existe en esta versión. " +
                "Elige un libro disponible; tu lectura sigue en Mateo 1."
        ).assertIsDisplayed()
    }

    @Test
    fun theMissingChapterMessageIsExact() {
        show(
            books.copy(
                versionName = "Reina Valera 1909",
                step = PickerStep.Chapters(john),
                chapterCount = 21,
                banner = PickerBanner.ChapterMissing(
                    "Reina Valera 1909",
                    "Juan",
                    22,
                    21,
                    "Génesis 1"
                )
            )
        )

        composeRule.onNodeWithText("Juan no tiene capítulo 22").assertIsDisplayed()
        composeRule.onNodeWithText(
            "En Reina Valera 1909, Juan tiene 21 capítulos. " +
                "Elige uno; tu lectura sigue en Génesis 1."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Juan · 21 capítulos").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Cerrar el selector").assertIsDisplayed()
    }

    @Test
    fun aBookWithOneChapterIsCountedInTheSingular() {
        show(books.copy(step = PickerStep.Chapters(oneChapter), chapterCount = 1))

        composeRule.onNodeWithText("Abdías · 1 capítulo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Volver a los libros").assertIsDisplayed()
    }

    @Test
    fun theVerseStepOffersTheWholeChapter() {
        val chosen = mutableListOf<Int?>()
        show(
            books.copy(step = PickerStep.Verses(john, chapter = 3, verseCount = 4)),
            onVerse = { chosen += it }
        )

        composeRule.onNodeWithText("Elegir versículo").assertIsDisplayed()
        composeRule.onNodeWithText("Juan 3 · Reina Valera Gómez 2004").assertIsDisplayed()
        composeRule.onNodeWithText("El versículo es opcional.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Volver a los capítulos").assertIsDisplayed()

        composeRule.onNodeWithText("Leer Juan 3 completo").performClick()
        composeRule.onNodeWithContentDescription("Versículo 2").performClick()

        assertEquals(listOf(null, 2), chosen)
    }

    @Test
    fun showsTheLoadingState() {
        show(PickerUiState())

        composeRule.onNodeWithContentDescription("Cargando libros").assertExists()
        composeRule.onNodeWithContentDescription("Cerrar el selector").assertIsDisplayed()
    }

    @Test
    fun theErrorStateOffersToRetry() {
        var retries = 0
        show(PickerUiState(loading = false, errorCode = ErrorCode.TIMEOUT), onRetry = { retries++ })

        composeRule.onNodeWithText("No se pudo cargar la lista de libros").assertIsDisplayed()
        composeRule.onNodeWithText("Inténtalo de nuevo.").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(1, retries)
    }

    @Test
    fun atDoubleFontSizeTheTargetsAreStillLargeEnough() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                EvangelizaTheme {
                    PickerScreen(
                        books.copy(step = PickerStep.Verses(john, chapter = 3, verseCount = 4)),
                        PickerActions(onLeave = {})
                    )
                }
            }
        }

        listOf("Volver a los capítulos", "Versículo 1").forEach {
            composeRule.onNodeWithContentDescription(it)
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
                .assertWidthIsAtLeast(48.dp)
        }
        composeRule.onNodeWithText("Leer Juan 3 completo").assertHeightIsAtLeast(48.dp)
    }

    private fun show(state: PickerUiState, onVerse: (Int?) -> Unit = {}, onRetry: () -> Unit = {}) {
        composeRule.setContent {
            EvangelizaTheme {
                PickerScreen(
                    state,
                    PickerActions(onLeave = {}, onVerse = onVerse, onRetry = onRetry)
                )
            }
        }
    }
}
