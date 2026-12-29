package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.FakeVectorDownloads
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.fakeVersion
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val CODE = "rv_1909"
private const val SIZE = 12_205_312L
private const val WAIT_MILLIS = 5_000L
private const val ANNOUNCED = "Descarga de la búsqueda por significado, 50 %"

/** The download card over the real Charlar route and a fake download service (AC-FR045-01, FR-049). */
class DownloadCardFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val downloads = FakeVectorDownloads()

    private fun open() {
        val reading = FakeReadingRepository(
            fakeVersion(CODE, listOf(bookInfo(1, chapterCount = 2, name = "Génesis")))
        )
        val container = FakeAppContainer(reading)
        runBlocking {
            container.activeVersion.select(CODE)
            container.aiNotice.acknowledge()
        }
        downloads.emit(CODE, DownloadState.Idle(SIZE))
        container.vectorDownloads = downloads
        composeRule.setContent {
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
    }

    private fun pick(mode: String) {
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON).performClick()
        composeRule.onNodeWithTag(mode).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun theOfferStartsTheDownloadAndTheProgressIsAnnounced() {
        open()
        pick(CharlarTags.MODE_DETALLE)

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(
                CharlarTags.DOWNLOAD_CARD
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("unos 12 MB", substring = true).assertExists()
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_PRIMARY).performClick()
        assertEquals(listOf(CODE), downloads.started)

        downloads.emit(CODE, DownloadState.Downloading(0, SIZE))
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(
                CharlarTags.DOWNLOAD_BAR
            ).fetchSemanticsNodes().isNotEmpty()
        }
        downloads.emit(CODE, DownloadState.Downloading(SIZE / 2, SIZE))
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(
                CharlarTags.DOWNLOAD_BAR
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(CharlarTags.ANNOUNCEMENT).assertExists()
        composeRule.onNodeWithText(ANNOUNCED).assertExists()
    }

    @Test
    fun switchingToBuscarRemovesTheCard() {
        open()
        pick(CharlarTags.MODE_DETALLE)
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_CARD).assertExists()

        pick(CharlarTags.MODE_BUSCAR)

        composeRule.onAllNodesWithTag(CharlarTags.DOWNLOAD_CARD).assertCountEquals(0)
    }
}
