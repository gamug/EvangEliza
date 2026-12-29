package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.settings.AiNoticeStatus
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val V1909 = "Reina Valera 1909"
private const val V1858 = "Reina Valera 1858"
private const val SIZE_1909 = 12_205_312L
private const val SIZE_1858 = 3_137_408L
private const val BAR = "Descarga de la búsqueda por significado"
private const val KEEP = "Puedes seguir leyendo; el modo Buscar sigue disponible."
private const val DOUBLE_FONT = 2f
private const val FORTY_PERCENT = 0.4f
private val TARGET_HEIGHT = 48.dp
private const val PART = 4_800_000L
private const val WHOLE = 12_000_000L
private val RUNNING = DownloadCard.Downloading(V1909, PART, WHOLE)

/** The stateless download card in the states of docs/design/vector-download.html (AC-FR045-01, AC-FR046-01). */
class DownloadCardScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private fun actions() = DownloadActions(
        onDownload = { calls += "download" },
        onPause = { calls += "pause" },
        onCancel = { calls += "cancel" },
        onDismiss = { calls += "dismiss" }
    )

    private fun show(
        card: DownloadCard?,
        mode: EffortMode = EffortMode.BUSCAR_EN_DETALLE,
        fontScale: Float = 1f,
        announcement: String = ""
    ) {
        val state = CharlarUiState(
            mode = mode,
            versionName = V1909,
            download = card,
            notice = AiNoticeStatus.SEEN
        )
        val charlar = CharlarActions(
            onDraftChange = {},
            onSubmit = {},
            onSelectMode = {},
            onOpenPassage = { _, _ -> },
            banner = BannerActions({}, {}, actions())
        )
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                EvangelizaTheme { CharlarScreen(state, charlar, announcement = announcement) }
            }
        }
    }

    private fun tap(tag: String, expected: String) {
        composeRule.onNodeWithTag(tag).performClick()
        assertEquals(listOf(expected), calls)
    }

    @Test
    fun theOfferNamesTheVersionAndTheSizeAndStartsTheDownload() {
        show(DownloadCard.Offer(V1909, SIZE_1909))

        composeRule.onNodeWithText("Búsqueda por significado").assertExists()
        composeRule.onNodeWithText("unos 12 MB", substring = true).assertExists()
        composeRule.onNodeWithText("Para $V1909 hace falta", substring = true)
            .assertExists()
        composeRule.onNodeWithText("Descargar").assertExists()
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_PRIMARY).assertHeightIsAtLeast(TARGET_HEIGHT)
        tap(CharlarTags.DOWNLOAD_PRIMARY, "download")
    }

    @Test
    fun theOfferOfTheSmallerVersionSaysThree() {
        show(DownloadCard.Offer(V1858, SIZE_1858))

        composeRule.onNodeWithText("unos 3 MB", substring = true).assertExists()
    }

    @Test
    fun noCardShowsInBuscar() {
        show(DownloadCard.Offer(V1909, SIZE_1909), mode = EffortMode.BUSCAR)

        composeRule.onAllNodesWithTag(CharlarTags.DOWNLOAD_CARD).assertCountEquals(0)
    }

    @Test
    fun downloadingShowsTheBarTheStatusAndPausar() {
        show(RUNNING)

        composeRule.onNodeWithText("Descargando la búsqueda por significado").assertExists()
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_STATUS)
            .assertTextEquals("4,8 MB de 12 MB · 40 %")
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_BAR)
            .assertContentDescriptionEquals(BAR)
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(FORTY_PERCENT, 0f..1f)
                )
            )
        composeRule.onNodeWithText("Pausar").assertExists()
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_PRIMARY).assertHeightIsAtLeast(TARGET_HEIGHT)
        tap(CharlarTags.DOWNLOAD_PRIMARY, "pause")
    }

    @Test
    fun cancelarCallsItsAction() {
        show(RUNNING)

        tap(CharlarTags.DOWNLOAD_CANCEL, "cancel")
    }

    @Test
    fun pausedShowsReanudarAndCancelar() {
        show(DownloadCard.Paused(V1909, PART, WHOLE))

        composeRule.onNodeWithText("En pausa · 4,8 MB de 12 MB").assertExists()
        composeRule.onNodeWithText("Cancelar").assertHeightIsAtLeast(TARGET_HEIGHT)
        tap(CharlarTags.DOWNLOAD_PRIMARY, "download")
        composeRule.onNodeWithText("Reanudar").assertExists()
    }

    @Test
    fun verifyingIsAnIndeterminateBarWithoutButtons() {
        show(DownloadCard.Verifying(V1909))

        composeRule.onNodeWithText("Comprobando el archivo…").assertExists()
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_BAR)
            .assertContentDescriptionEquals("Comprobación del archivo")
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo.Indeterminate
                )
            )
        composeRule.onAllNodesWithTag(CharlarTags.DOWNLOAD_PRIMARY).assertCountEquals(0)
        composeRule.onAllNodesWithTag(CharlarTags.DOWNLOAD_CANCEL).assertCountEquals(0)
    }

    @Test
    fun doneShowsTheMessageAndCerrarAvisoDismisses() {
        show(DownloadCard.Done(V1909))

        composeRule.onNodeWithText("Búsqueda por significado lista").assertExists()
        composeRule.onNodeWithText(
            "Buscar en detalle ya usa la búsqueda por significado en $V1909."
        ).assertExists()
        composeRule.onNodeWithContentDescription(
            "Cerrar aviso"
        ).assertHeightIsAtLeast(TARGET_HEIGHT)
        tap(CharlarTags.DOWNLOAD_CLOSE, "dismiss")
    }

    private fun assertProblem(
        problem: DownloadProblem,
        title: String,
        reason: String,
        button: String
    ) {
        show(DownloadCard.Problem(V1909, problem))

        composeRule.onNodeWithText(title).assertExists()
        composeRule.onNodeWithText(reason).assertExists()
        composeRule.onNodeWithText(KEEP).assertExists()
        composeRule.onNodeWithText(button).assertHeightIsAtLeast(TARGET_HEIGHT)
        tap(CharlarTags.DOWNLOAD_PRIMARY, "download")
    }

    @Test
    fun aLostConnectionOffersReanudarAndCancelar() {
        assertProblem(
            DownloadProblem.CONNECTION_LOST,
            "La descarga se interrumpió",
            "Motivo: se perdió la conexión.",
            "Reanudar"
        )
        composeRule.onNodeWithText("Cancelar").assertExists()
    }

    @Test
    fun aServerFailureOffersReintentar() {
        assertProblem(
            DownloadProblem.SERVER,
            "No se pudo descargar",
            "Motivo: el servidor no respondió.",
            "Reintentar"
        )
    }

    @Test
    fun aFailedCheckSaysTheFileIsNotValid() {
        assertProblem(
            DownloadProblem.CHECK_FAILED,
            "El archivo no es válido",
            "Motivo: el archivo no corresponde a esta versión de la app y se descartó.",
            "Reintentar"
        )
    }

    @Test
    fun aFullStorageAndAnUnknownErrorGiveTheirReason() {
        show(DownloadCard.Problem(V1909, DownloadProblem.STORAGE_FULL))
        composeRule.onNodeWithText(
            "Motivo: no hay espacio suficiente en el dispositivo."
        ).assertExists()
    }

    @Test
    fun anUnknownErrorGivesTheGenericReason() {
        show(DownloadCard.Problem(V1909, DownloadProblem.UNKNOWN))

        composeRule.onNodeWithText("Motivo: ocurrió un error inesperado.").assertExists()
    }

    @Test
    fun atDoubleFontSizeTheDownloadingCardKeepsItsTextAndButtons() {
        show(RUNNING, fontScale = DOUBLE_FONT)

        composeRule.onNodeWithText(
            "Descargando la búsqueda por significado"
        ).performScrollTo().assertExists()
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_STATUS).performScrollTo().assertExists()
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_PRIMARY).performScrollTo()
            .assertHeightIsAtLeast(TARGET_HEIGHT)
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_CANCEL).performScrollTo()
            .assertHeightIsAtLeast(TARGET_HEIGHT)
    }

    @Test
    fun atDoubleFontSizeTheInterruptedCardKeepsItsTextAndButtons() {
        show(DownloadCard.Problem(V1909, DownloadProblem.CONNECTION_LOST), fontScale = DOUBLE_FONT)

        composeRule.onNodeWithText("La descarga se interrumpió").performScrollTo().assertExists()
        composeRule.onNodeWithText(
            "Motivo: se perdió la conexión."
        ).performScrollTo().assertExists()
        composeRule.onNodeWithText(KEEP).performScrollTo().assertExists()
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_PRIMARY).performScrollTo()
            .assertHeightIsAtLeast(TARGET_HEIGHT)
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_CANCEL).performScrollTo()
            .assertHeightIsAtLeast(TARGET_HEIGHT)
    }

    @Test
    fun anAnnouncementIsReadPolitely() {
        show(RUNNING, announcement = "$BAR, 50 %")

        composeRule.onNodeWithTag(CharlarTags.ANNOUNCEMENT)
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
        composeRule.onNodeWithText("$BAR, 50 %").assertExists()
    }
}
