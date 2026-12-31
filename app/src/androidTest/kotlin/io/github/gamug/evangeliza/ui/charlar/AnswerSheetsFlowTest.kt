package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.charlar.AnswerBlock
import io.github.gamug.evangeliza.domain.charlar.AnswerPart
import io.github.gamug.evangeliza.domain.charlar.AnswerSection
import io.github.gamug.evangeliza.domain.charlar.CheckedAnswer
import io.github.gamug.evangeliza.domain.charlar.Citation
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.EffortRouting
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.fakeVersion
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 5_000L
private const val JOHN = 43
private const val JOHN_CHAPTERS = 3
private const val VERSES_PER_CHAPTER = 20
private val JOHN_3_16 = Citation(listOf(Verse(VerseId(JOHN, 3, 16), "Porque de tal manera amó")))

/** The router of this test: every AI question gets one answer with one citation. */
private object AnsweringRouter : EffortRouting {
    override suspend fun route(
        mode: EffortMode,
        query: String,
        version: VersionInfo,
        onPhase: (DetallePhase) -> Unit
    ): EffortAnswer {
        val answer = CheckedAnswer(
            versionCode = version.code,
            sections = listOf(
                AnswerSection(
                    AnswerPart.EXPLANATION,
                    listOf(AnswerBlock.Paragraph("Dios amó.", listOf(JOHN_3_16)))
                )
            ),
            dropped = 0,
            truncated = false
        )
        return EffortAnswer.Detalle(version, answer, mapOf(JOHN to "Juan"), ChatAnswer("Dios amó."))
    }
}

private fun bibleWithJohn() = FakeReadingRepository(
    fakeVersion(
        "rvg_2004",
        listOf(bookInfo(JOHN, chapterCount = JOHN_CHAPTERS, name = "Juan")),
        versesPerChapter = VERSES_PER_CHAPTER
    )
)

/** The shell with the real Charlar screen, answering with one cited answer (AC-FR019-01, AC-FR020-01). */
class AnswerSheetsFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val restoration = StateRestorationTester(composeRule)

    @Before
    fun setUp() {
        val container = FakeAppContainer(bibleWithJohn()).apply { routing = AnsweringRouter }
        restoration.setContent {
            EvangelizaTheme {
                AppShell(
                    leerScreens = rememberReaderScreens(container, focusTitle = false),
                    otherScreens = OtherTabScreens(
                        charlar = rememberCharlarScreens(container),
                        ajustes = rememberAjustesScreens(container)
                    )
                )
            }
        }
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON).performClick()
        composeRule.onNodeWithTag(CharlarTags.MODE_DETALLE).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(CharlarTags.NOTICE).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(CharlarTags.NOTICE_OK).performClick()
        composeRule.onNodeWithTag(CharlarTags.FIELD).performTextInput("¿Qué es el amor?")
        composeRule.onNodeWithTag(CharlarTags.SEND).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(CharlarTags.ANSWER).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun chip() = composeRule.onNodeWithTag(CharlarTags.citation(VerseId(JOHN, 3, 16)))

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun aChipOpensThePreviewAndAbrirCapituloOpensTheReader() {
        chip().performClick()
        composeRule.onNodeWithTag(CharlarTags.PREVIEW).assertExists()

        composeRule.onNodeWithTag(CharlarTags.PREVIEW_OPEN).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(READER_TITLE_TAG).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Juan 3")
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsSelected()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(CharlarTags.ANSWER).assertExists()
        composeRule.onAllNodesWithTag(CharlarTags.PREVIEW).assertCountIsZero()
    }

    @Test
    fun theOpenPreviewSurvivesRotation() {
        chip().performClick()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CharlarTags.PREVIEW).assertExists()
    }

    @Test
    fun theOpenAnswerSheetSurvivesRotation() {
        composeRule.onNodeWithTag(CharlarTags.ANSWER_ACTIONS).performClick()
        composeRule.onNodeWithTag(CharlarTags.ANSWER_SHEET).assertExists()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CharlarTags.ANSWER_SHEET).assertExists()
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountIsZero() =
    fetchSemanticsNodes(atLeastOneRootRequired = false).let {
        check(it.isEmpty()) { "expected no nodes but found ${it.size}" }
    }
