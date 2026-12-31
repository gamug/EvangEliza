package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val MESSAGE = "No se pudo guardar"

/** The notice "No se pudo guardar" over the text field of Charlar (WI-032, answer 73). */
class ChatFailureNoticeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(CharlarUiState(mode = EffortMode.BUSCAR))
    private var retried = 0
    private var dismissed = 0

    private fun show(failure: ChatFailure?) {
        state = state.copy(failure = failure)
        val actions = CharlarActions(
            onDraftChange = {},
            onSubmit = {},
            onSelectMode = {},
            onOpenPassage = { _, _ -> },
            banner = BannerActions(
                onUseBuscar = {},
                onRetry = {},
                notice = NoticeActions(
                    onRetryFailure = { retried++ },
                    onDismissFailure = { dismissed++ }
                )
            )
        )
        composeRule.setContent { EvangelizaTheme { CharlarScreen(state, actions) } }
    }

    @Test
    fun noNoticeShowsWithoutAFailure() {
        show(failure = null)

        composeRule.onNodeWithText(MESSAGE).assertDoesNotExist()
    }

    @Test
    fun theNoticeShowsAboveTheTextFieldWithReintentar() {
        show(ChatFailure.Save(attempt = 1))

        composeRule.onNodeWithText(MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").assertIsDisplayed()
        val notice = composeRule.onNodeWithText(MESSAGE).getUnclippedBoundsInRoot()
        val field = composeRule.onNodeWithTag(CharlarTags.FIELD).getUnclippedBoundsInRoot()
        assertTrue("the notice is above the field", notice.bottom <= field.top)
    }

    @Test
    fun reintentarCallsTheRetryOnce() {
        show(ChatFailure.Save(attempt = 1))

        composeRule.onNodeWithText("Reintentar").performClick()
        composeRule.waitForIdle()

        assertEquals(1, retried)
        assertEquals(0, dismissed)
    }

    @Test
    fun theNoticeGoesWhenTheFailureIsCleared() {
        show(ChatFailure.Save(attempt = 1))
        composeRule.onNodeWithText(MESSAGE).assertIsDisplayed()

        state = state.copy(failure = null)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(MESSAGE).assertDoesNotExist()
        assertEquals(0, dismissed)
    }
}
