package io.github.gamug.evangeliza.ui.reader

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReaderScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showsTheHeadingAndReadsTheVersesWithTheirNumbers() {
        showApp(twoChapterRepository())

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 1")
        composeRule.onNodeWithText("Capítulo 1").assertIsDisplayed()
        composeRule
            .onNodeWithText("Versículo 1. Frase inventada 1 Versículo 2.", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun thePillsMoveInsideTheBookAndStopAtItsEnds() {
        showApp(twoChapterRepository())

        composeRule.onNodeWithContentDescription("Capítulo anterior")
            .assertTextContains("Anterior")
            .assertIsNotEnabled()
            .performClick()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 1")

        composeRule.onNodeWithContentDescription("Capítulo siguiente: Génesis 2")
            .assertTextContains("Siguiente")
            .assertIsEnabled()
            .performClick()

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 2")
        composeRule.onNodeWithContentDescription("Capítulo anterior: Génesis 1").assertIsEnabled()
        composeRule.onNodeWithContentDescription("Capítulo siguiente")
            .assertTextContains("Siguiente")
            .assertIsNotEnabled()
            .performClick()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 2")
    }

    @Test
    fun aFailedChapterShowsTheErrorAndRetryRecovers() {
        val repository = twoChapterRepository()
        repository.failWith = DomainException(ErrorCode.TIMEOUT, "slow")
        showApp(repository)

        composeRule.onNodeWithText("No se pudo abrir este capítulo").assertIsDisplayed()
        composeRule.onNodeWithText("Tu posición de lectura no cambió. Inténtalo de nuevo.")
            .assertIsDisplayed()

        repository.failWith = null
        composeRule.onNodeWithText("Reintentar").performClick()

        composeRule.onNodeWithText("Capítulo 1").assertIsDisplayed()
    }

    @Test
    fun theLoadingStateAppearsOnlyAfterADelay() {
        composeRule.mainClock.autoAdvance = false
        show(ReaderUiState.Loading("Génesis 1"))
        composeRule.mainClock.advanceTimeBy(SKELETON_DELAY_MILLIS / 2)
        composeRule.onNodeWithContentDescription("Cargando Génesis 1").assertDoesNotExist()

        composeRule.mainClock.advanceTimeBy(SKELETON_DELAY_MILLIS)

        composeRule.onNodeWithContentDescription("Cargando Génesis 1").assertExists()
    }

    @Test
    fun atDoubleFontSizeThePillsAreReachedByScrolling() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                EvangelizaTheme {
                    ReaderScreen(loaded(chapter(verseCount = 30), verse = null), noActions())
                }
            }
        }

        listOf("Capítulo anterior", "Capítulo siguiente: Génesis 2").forEach {
            composeRule.onNodeWithContentDescription(it)
                .performScrollTo()
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun aSelectedVerseIsScrolledIntoView() {
        var scrolled = 0
        composeRule.setContent {
            EvangelizaTheme {
                ReaderScreen(
                    loaded(chapter(verseCount = 60), verse = 60),
                    noActions(onScrolled = { scrolled++ })
                )
            }
        }
        composeRule.waitForIdle()

        assertEquals(1, scrolled)
        // The pills are under the last verse, so they are on screen once it is.
        composeRule.onNodeWithContentDescription("Capítulo siguiente: Génesis 2")
            .assertIsDisplayed()
    }

    @Test
    fun theInitialStartsAtTheTopOfTheFirstLineAndTheTextWrapsUnderIt() {
        val textState = ChapterTextState()
        composeRule.setContent {
            EvangelizaTheme {
                ChapterText(chapter(verseCount = 20).verses, dropCap = true, state = textState)
            }
        }
        composeRule.waitForIdle()

        val layout = checkNotNull(textState.layout)
        val geometry = checkNotNull(layout.geometry)
        val initial = checkNotNull(layout.initial)
        val side = checkNotNull(layout.side)
        val rest = checkNotNull(layout.rest)
        val firstLineTop = side.y + side.result.getLineTop(0)
        assertEquals(geometry.initialTop(initial.result.size.height.toFloat()), initial.y, 0.5f)
        assertEquals(0f, firstLineTop, 0.5f)
        assertEquals(geometry.floatW, side.x, 0f)
        assertEquals(geometry.wrapLines, side.result.lineCount)
        assertEquals(0f, rest.x, 0f)
        assert(rest.y + rest.result.getLineTop(0) >= geometry.floatH)
        assertEquals(0f, checkNotNull(textState.verseTop(1)), 0.5f)
    }

    // The layout numbers cannot tell where the glyphs are, so this one looks at the pixels.
    @Test
    fun theTopOfTheInitialLinesUpWithTheTopOfTheFirstLine() {
        val textState = ChapterTextState()
        composeRule.setContent {
            EvangelizaTheme {
                ChapterText(chapter(verseCount = 8).verses, dropCap = true, state = textState)
            }
        }
        composeRule.waitForIdle()
        val layout = checkNotNull(textState.layout)
        val side = checkNotNull(layout.side)
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        val background = pixels[pixels.width - 1, pixels.height - 1]

        fun inkTop(columns: IntRange): Int = (0 until pixels.height).first { y ->
            columns.any { x -> pixels[x, y] != background }
        }

        val initialTop = inkTop(0 until side.x.toInt())
        val firstLineTop = inkTop(side.x.toInt() until pixels.width)
        val tolerance = with(composeRule.density) { 4.dp.toPx() }
        assertEquals(firstLineTop.toFloat(), initialTop.toFloat(), tolerance)
    }

    @Test
    fun aLaterChapterHasNoInitial() {
        val textState = ChapterTextState()
        composeRule.setContent {
            EvangelizaTheme {
                ChapterText(chapter(verseCount = 3).verses, dropCap = false, state = textState)
            }
        }
        composeRule.waitForIdle()

        val layout = checkNotNull(textState.layout)
        assertEquals(null, layout.initial)
        assertEquals(0f, checkNotNull(layout.rest).y, 0f)
    }

    @Test
    fun theTabsCardShowsItsTextsAndEntendidoHidesIt() {
        val tabsCard = quietTabsCard()
        runBlocking { tabsCard.markPending() }
        showApp(twoChapterRepository(), tabsCard)

        composeRule.onNodeWithText("Tres pestañas").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Leer, Charlar y Ajustes. En Charlar buscas pasajes sin conexión o " +
                "preguntas a la IA. Toca un versículo para guardarlo o resaltarlo."
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsDisplayed()

        composeRule.onNodeWithText("Entendido").performClick()

        composeRule.onNodeWithText("Tres pestañas").assertDoesNotExist()
    }

    @Test
    fun theTabsCardStaysAfterBack() {
        val tabsCard = quietTabsCard()
        runBlocking { tabsCard.markPending() }
        showApp(twoChapterRepository(), tabsCard)

        composeRule.onNodeWithTag(READER_TITLE_TAG).performClick()
        composeRule.onNodeWithText("Elegir libro").assertIsDisplayed()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Tres pestañas").assertIsDisplayed()
    }

    @Test
    fun atDoubleFontSizeEntendidoIsStillAFullTarget() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                EvangelizaTheme {
                    ReaderScreen(
                        loaded(chapter(verseCount = 30), verse = null),
                        noActions(),
                        onDismissTabsCard = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Entendido")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun aSwipeToTheLeftAsksForTheNextChapterOnce() {
        val calls = showSwiping(number = 1)

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }

        assertEquals(listOf("next"), calls)
    }

    @Test
    fun aSwipeToTheRightAsksForThePreviousChapterOnce() {
        val calls = showSwiping(number = 2)

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeRight() }

        assertEquals(listOf("previous"), calls)
    }

    @Test
    fun noSwipeGoesBeforeTheFirstChapter() {
        val calls = showSwiping(number = 1)

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeRight() }

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun noSwipeGoesPastTheLastChapter() {
        val calls = showSwiping(number = 2)

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }

        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun aVerticalSwipeDoesNotChangeTheChapter() {
        val calls = showSwiping(number = 1)

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeUp() }
        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeDown() }

        assertEquals(emptyList<String>(), calls)
    }

    private fun showSwiping(number: Int): List<String> {
        val calls = mutableListOf<String>()
        composeRule.setContent {
            EvangelizaTheme {
                ReaderScreen(
                    loaded(chapter(verseCount = 30, number = number), verse = null),
                    noActions(
                        onPrevious = { calls += "previous" },
                        onNext = { calls += "next" }
                    )
                )
            }
        }
        composeRule.waitForIdle()
        return calls
    }

    private fun showApp(
        repository: FakeReadingRepository,
        tabsCard: TabsCardNotice = quietTabsCard()
    ) {
        val container = FakeAppContainer(repository, tabsCard)
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(leerScreens = rememberReaderScreens(container, focusTitle = false))
            }
        }
    }

    private fun show(state: ReaderUiState) {
        composeRule.setContent {
            EvangelizaTheme { ReaderScreen(state, noActions()) }
        }
    }

    private fun noActions(
        onScrolled: () -> Unit = {},
        onPrevious: () -> Unit = {},
        onNext: () -> Unit = {},
        onSearchText: ((String) -> Unit)? = null
    ) = ReaderActions(
        onPrevious = onPrevious,
        onNext = onNext,
        onRetry = {},
        navigation = ReaderNavigation(onOpenPicker = {}, onOpenReadingSettings = {}),
        progress = ReaderProgress(onScrolledToVerse = onScrolled, onChapterDrawn = {}),
        text = ReaderTextActions(onShareText = {}, onSearchText = onSearchText)
    )

    private fun loaded(chapter: Chapter, verse: Int?) =
        ReaderUiState.Loaded(chapter, scrollToVerse = verse, requestId = 1)

    private fun chapter(verseCount: Int, number: Int = 1) = Chapter(
        version = versionInfo("rvg_2004"),
        book = bookInfo(1, chapterCount = 2, name = "Génesis"),
        number = number,
        verses = (1..verseCount).map {
            Verse(
                VerseId(1, number, it),
                "Frase inventada bastante larga para ocupar varias líneas."
            )
        }
    )
}
