package io.github.gamug.evangeliza.ui.chats

import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.history.DaySection
import io.github.gamug.evangeliza.ui.history.HistoryGroup
import io.github.gamug.evangeliza.ui.history.historyTime
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val MINUTE = 60_000L
private const val TALL = 800
private const val LOW = 360
private const val LARGE_TEXT = 2f
private const val FAITH = "¿Qué enseña la Biblia sobre la fe?"
private const val PARDON = "El perdón de los enemigos"
private const val OTHER = "Un chat de otro modo"

/** S-16: the panel of the saved chats with every state of its list and its switch (compile only on the JVM). */
class SavedChatsPanelTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val zone = ZoneId.systemDefault()
    private val now = System.currentTimeMillis()
    private val faith = chat(1, FAITH, EffortMode.BUSCAR_EN_DETALLE, now - 5 * MINUTE)
    private val pardon = chat(2, PARDON, EffortMode.BUSCAR, now - 30 * MINUTE)
    private val unknown = chat(3, OTHER, EffortMode.BUSCAR, now - 40 * MINUTE, known = false)
    private val ui = mutableStateOf(SavedChatsUiState())
    private val opened = mutableListOf<Long>()
    private val saving = mutableListOf<Boolean>()
    private val deleted = mutableListOf<DeleteTarget>()
    private val renamed = mutableListOf<Long>()
    private var saved = 0
    private var cancelled = 0
    private var created = 0
    private var retried = 0
    private var closed = 0

    private fun chat(id: Long, title: String, mode: EffortMode, at: Long, known: Boolean = true) =
        SavedConversation(id, title, mode, known, at, at)

    private fun loaded(vararg chats: SavedConversation) = SavedChatsUiState(
        list = SavedChatsList.Loaded(listOf(DaySection(HistoryGroup.TODAY, chats.toList())), zone)
    )

    private fun show(
        state: SavedChatsUiState,
        open: Long? = null,
        fontScale: Float = 1f,
        height: Int = TALL,
        notice: String? = null
    ) {
        ui.value = state
        val actions = SavedChatsActions(
            onNew = { created++ },
            onOpen = { opened += it },
            onRetry = { retried++ },
            onSaving = { saving += it },
            onClose = { closed++ },
            rows = RowActions(
                onDelete = { deleted += it },
                onRename = { renamed += it.id },
                onSave = { saved++ },
                onCancel = { cancelled++ }
            )
        )
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                EvangelizaTheme {
                    Box(Modifier.height(height.dp)) {
                        SavedChatsPanel(ui.value, open, actions) {
                            notice?.let { Text(it) }
                            DeleteSpoken(ui.value.announcement)
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    // The row of a chat, not its button "Opciones de <título>".
    private fun description(text: String) = hasContentDescription(text, substring = true) and
        !hasContentDescription("Opciones de ", substring = true)

    private fun options(title: String) = hasContentDescription("Opciones de $title")

    @Test
    fun chatsShowTheirGroupTitleModeAndTime() {
        show(loaded(faith, pardon))

        composeRule.onNodeWithText("Hoy").assertIsDisplayed()
        composeRule.onNodeWithText(FAITH).assertIsDisplayed()
        composeRule.onNodeWithText("Buscar en detalle").assertIsDisplayed()
        val is24Hour = DateFormat.is24HourFormat(composeRule.activity)
        val time = historyTime(HistoryGroup.TODAY, faith.updatedAt, zone, is24Hour)
        composeRule.onNodeWithText(time).assertIsDisplayed()
        composeRule.onNode(description("$PARDON, Buscar, hoy,")).assertIsDisplayed()
    }

    @Test
    fun aChatWithAnUnknownModeShowsNoModeLine() {
        show(loaded(unknown))

        composeRule.onAllNodesWithText("Buscar", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNode(description("$OTHER, hoy,")).assertIsDisplayed()
    }

    @Test
    fun theOpenChatIsMarkedAndReadAsOpen() {
        show(loaded(faith, pardon), open = 1L)

        composeRule.onNode(description("Chat abierto. $FAITH")).assertIsSelected()
        composeRule.onNode(description(PARDON)).assertIsNotSelected()
        composeRule.onAllNodes(description("Chat abierto.")).assertCountEquals(1)
    }

    @Test
    fun tappingAChatNewChatAndCloseCallTheirActions() {
        show(loaded(faith, pardon))

        composeRule.onNode(description(PARDON)).performClick()
        composeRule.onNodeWithText("Nuevo chat").performClick()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(listOf(2L), opened)
        assertEquals(1, created)
        assertEquals(1, closed)
    }

    @Test
    fun waitingDrawsNothingAndLoadingShowsPlaceholders() {
        show(SavedChatsUiState())

        composeRule.onAllNodesWithText("Cargando chats…").assertCountEquals(0)
        composeRule.onAllNodes(description("Cargando chats…")).assertCountEquals(0)
        composeRule.onAllNodesWithText("Aún no tienes chats guardados").assertCountEquals(0)

        composeRule.runOnUiThread { ui.value = SavedChatsUiState(list = SavedChatsList.Loading) }
        composeRule.onNode(description("Cargando chats…")).assertIsDisplayed()
    }

    @Test
    fun anEmptyListSaysWhyWithTheSwitchOnAndOff() {
        show(SavedChatsUiState(list = SavedChatsList.Empty, saving = true))

        composeRule.onNodeWithText("Aún no tienes chats guardados").assertIsDisplayed()
        composeRule.onNodeWithText("Tus preguntas en Charlar aparecerán aquí.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Guarda tus chats en este dispositivo.").assertIsDisplayed()

        composeRule.runOnUiThread {
            ui.value = SavedChatsUiState(list = SavedChatsList.Empty, saving = false)
        }
        composeRule.onNodeWithText("Guardar historial está desactivado.").assertIsDisplayed()
        composeRule.onNodeWithText("Los chats nuevos no se guardarán.").assertIsDisplayed()
    }

    @Test
    fun aFailedReadShowsTheMessageAndReintentarReadsAgain() {
        show(SavedChatsUiState(list = SavedChatsList.Error))

        composeRule.onNodeWithText("No se pudieron cargar tus chats").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(1, retried)
    }

    @Test
    fun theSwitchIsOneSwitchRowThatReportsTheNewValue() {
        show(loaded(faith), notice = null)

        val row = composeRule.onNode(isToggleable())
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        row.assertIsOn()
        row.performClick()

        assertEquals(listOf(false), saving)
        composeRule.runOnUiThread { ui.value = loaded(faith).copy(saving = false) }
        composeRule.onNode(isToggleable()).assertIsOff()
        composeRule.onNode(isToggleable()).assert(hasText("Guardar historial"))
    }

    @Test
    fun eachChatHasAnOptionsButtonOfFortyEightDpOutsideTheRowThatOpensIt() {
        show(loaded(faith, pardon))

        composeRule.onNode(options(FAITH)).assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNode(options(PARDON)).assertIsDisplayed()
        // The button is a node of its own: the row and the button both name the chat.
        composeRule.onAllNodes(hasContentDescription(FAITH, substring = true)).assertCountEquals(2)
        composeRule.onNode(options(PARDON)).performClick()
        assertTrue(opened.isEmpty())
    }

    @Test
    fun theMenuHasCambiarNombreBeforeBorrarAndEachAsksForItsChat() {
        show(loaded(faith, pardon))

        composeRule.onNode(options(PARDON)).performClick()
        composeRule.onNodeWithText("Borrar").assertIsDisplayed()
        composeRule.onNodeWithText("Cambiar nombre").assertIsDisplayed()
        val rename = composeRule.onNodeWithText("Cambiar nombre").getBoundsInRoot()
        val delete = composeRule.onNodeWithText("Borrar").getBoundsInRoot()
        assertTrue(rename.bottom <= delete.top)
        composeRule.onNodeWithText("Cambiar nombre").performClick()
        assertEquals(listOf(2L), renamed)
        assertTrue(deleted.isEmpty())

        composeRule.onNode(options(PARDON)).performClick()
        composeRule.onNodeWithText("Borrar").performClick()

        assertEquals(listOf<DeleteTarget>(DeleteTarget.One(2L, PARDON)), deleted)
        composeRule.onAllNodesWithText("Borrar").assertCountEquals(0)
    }

    @Test
    fun theRowOfTheChatThatIsRenamedBecomesTheFieldAndTheOthersStay() {
        val session = RenameSession(2L, PARDON, TextFieldState(PARDON))
        show(loaded(faith, pardon).copy(renaming = session))

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Nombre del chat").assertIsDisplayed()
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag(RENAME_CANCEL_TAG).assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithContentDescription("Guardar nombre").assertExists()
        composeRule.onNodeWithContentDescription("Cancelar el cambio de nombre").assertExists()
        composeRule.onAllNodes(options(PARDON)).assertCountEquals(0)
        composeRule.onNode(options(FAITH)).assertIsDisplayed()
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).performClick()
        composeRule.onNodeWithTag(RENAME_CANCEL_TAG).performClick()
        assertEquals(1, saved)
        assertEquals(1, cancelled)
    }

    @Test
    fun guardarNombreIsOffWithAnEmptyFieldAndEverythingIsOffWhileSaving() {
        val empty = RenameSession(2L, PARDON, TextFieldState(""))
        show(loaded(faith, pardon).copy(renaming = empty))
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(RENAME_CANCEL_TAG).assertIsEnabled()

        composeRule.runOnUiThread {
            ui.value = loaded(faith, pardon)
                .copy(renaming = RenameSession(2L, PARDON, TextFieldState("x"), saving = true))
        }
        composeRule.onNodeWithTag(RENAME_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(RENAME_CANCEL_TAG).assertIsNotEnabled()
    }

    @Test
    fun theFieldOfTheNameIsNotHiddenByTheKeyboardAtLittleHeight() {
        val session = RenameSession(3L, OTHER, TextFieldState(OTHER))
        show(loaded(faith, pardon, unknown).copy(renaming = session), height = LOW)

        composeRule.onNodeWithTag(RENAME_FIELD_TAG).assertIsDisplayed()
    }

    @Test
    fun borrarTodoIsTheLastRowOfTheFooterAndAsksToDeleteEverything() {
        show(loaded(faith, pardon))

        val all = composeRule.onNodeWithTag(DELETE_ALL_TAG)
        all.assertIsDisplayed().assertIsEnabled()
        val switch = composeRule.onNode(isToggleable()).getBoundsInRoot()
        assertTrue(all.getBoundsInRoot().top >= switch.bottom)
        all.performClick()

        assertEquals(listOf<DeleteTarget>(DeleteTarget.All), deleted)
    }

    @Test
    fun borrarTodoIsOffWhileWaitingLoadingEmptyAndAfterAFailedRead() {
        val states = listOf(
            SavedChatsList.Waiting,
            SavedChatsList.Loading,
            SavedChatsList.Empty,
            SavedChatsList.Error
        )
        show(SavedChatsUiState(list = states.first()))

        states.forEach { list ->
            composeRule.runOnUiThread { ui.value = SavedChatsUiState(list = list) }
            composeRule.onNodeWithTag(DELETE_ALL_TAG).assertIsDisplayed().assertIsNotEnabled()
        }
        composeRule.onNodeWithTag(DELETE_ALL_TAG).performClick()
        assertTrue(deleted.isEmpty())

        composeRule.runOnUiThread { ui.value = loaded(faith) }
        composeRule.onNodeWithTag(DELETE_ALL_TAG).assertIsEnabled()
    }

    @Test
    fun theNoticeStaysInViewAtLittleHeightWhileTheFooterScrolls() {
        show(loaded(faith, pardon, unknown), height = LOW, notice = "No se pudo borrar")

        composeRule.onNodeWithText("No se pudo borrar").assertIsDisplayed()
        composeRule.onNodeWithTag(SAVED_CHATS_LIST_TAG).performScrollToNode(isToggleable())
        composeRule.onNodeWithText("No se pudo borrar").assertIsDisplayed()
        composeRule.onNodeWithTag(SAVED_CHATS_LIST_TAG).performScrollToNode(
            hasTestTag(DELETE_ALL_TAG)
        )
        composeRule.onNodeWithTag(DELETE_ALL_TAG).assertIsDisplayed()
    }

    @Test
    fun theNoticeStaysInViewAtTwoHundredPercentText() {
        show(
            loaded(faith, pardon, unknown),
            fontScale = LARGE_TEXT,
            height = LOW + 200,
            notice = "No se pudo borrar"
        )

        composeRule.onNodeWithText("No se pudo borrar").assertIsDisplayed()
        composeRule.onNodeWithTag(SAVED_CHATS_LIST_TAG).performScrollToNode(isToggleable())
        composeRule.onNodeWithText("No se pudo borrar").assertIsDisplayed()
    }

    @Test
    fun afterADeletionTheFocusGoesToTheTitleAndTheEndIsReadAloud() {
        show(loaded(faith, pardon))
        composeRule.onAllNodes(hasTestTag(DELETE_SPOKEN_TAG)).assertCountEquals(0)

        composeRule.runOnUiThread {
            ui.value = loaded(faith).copy(announcement = DeleteAnnouncement(false, 1))
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Chats guardados").assertIsFocused()
        composeRule.onNodeWithTag(DELETE_SPOKEN_TAG).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.LiveRegion,
                LiveRegionMode.Polite
            )
        )
        composeRule.onNodeWithTag(DELETE_SPOKEN_TAG).assert(
            hasContentDescription("Chat borrado")
        )

        composeRule.runOnUiThread {
            ui.value = SavedChatsUiState(
                list = SavedChatsList.Empty,
                announcement = DeleteAnnouncement(true, 2)
            )
        }
        composeRule.onNodeWithTag(DELETE_SPOKEN_TAG).assert(
            hasContentDescription("Se borraron todos los chats")
        )
    }

    @Test
    fun theNoticeShowsRightAboveTheSwitch() {
        show(loaded(faith), notice = "No se pudo guardar")

        val notice = composeRule.onNodeWithText("No se pudo guardar").getBoundsInRoot()
        val switch = composeRule.onNode(isToggleable()).getBoundsInRoot()
        assertTrue(notice.bottom <= switch.top)
    }

    @Test
    fun theSwitchStaysFixedAtTheBottomWhenThereIsRoom() {
        show(loaded(faith, pardon, unknown))

        composeRule.onNode(isToggleable()).assertIsDisplayed()
    }

    @Test
    fun atTwoHundredPercentTextTheSwitchIsReachedByScrolling() {
        show(loaded(faith, pardon, unknown), fontScale = LARGE_TEXT, height = LOW + 200)

        composeRule.onNodeWithTag(SAVED_CHATS_LIST_TAG).performScrollToNode(isToggleable())
        composeRule.onNode(isToggleable()).assertIsDisplayed()
    }

    @Test
    fun withLittleHeightTheSwitchIsReachedByScrolling() {
        show(loaded(faith, pardon, unknown), height = LOW)

        composeRule.onNodeWithTag(SAVED_CHATS_LIST_TAG).performScrollToNode(isToggleable())
        composeRule.onNode(isToggleable()).assertIsDisplayed()
    }
}
