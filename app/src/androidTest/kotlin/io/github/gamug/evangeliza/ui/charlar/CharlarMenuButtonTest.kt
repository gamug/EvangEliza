package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val MENU = "Abrir chats guardados"

/** The menu button of the top bar of Charlar: it shows only when the screen is given a way to open the drawer. */
class CharlarMenuButtonTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var opened = 0

    private fun show(onOpenDrawer: (() -> Unit)?) {
        val actions = CharlarActions(
            onDraftChange = {},
            onSubmit = {},
            onSelectMode = {},
            onOpenPassage = { _, _ -> },
            banner = BannerActions(onUseBuscar = {}, onRetry = {}),
            settings = SettingsActions(onOpenDrawer = onOpenDrawer)
        )
        composeRule.setContent {
            EvangelizaTheme { CharlarScreen(CharlarUiState(), actions) }
        }
    }

    @Test
    fun theButtonOpensTheDrawer() {
        show { opened++ }

        composeRule.onNodeWithContentDescription(MENU).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(MENU).performClick()

        assertEquals(1, opened)
    }

    @Test
    fun withoutAnActionThereIsNoButton() {
        show(onOpenDrawer = null)

        composeRule.onNodeWithContentDescription(MENU).assertDoesNotExist()
        composeRule.onNodeWithText("Charlar").assertIsDisplayed()
    }

    @Test
    fun theTitleStaysCentredWithTheButton() {
        show { opened++ }

        assertEquals(0f, offCentre(), 1f)
    }

    @Test
    fun theTitleStaysCentredWithoutTheButton() {
        show(onOpenDrawer = null)

        assertEquals(0f, offCentre(), 1f)
    }

    private fun offCentre(): Float {
        val title = composeRule.onNodeWithText("Charlar").getUnclippedBoundsInRoot()
        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        return (title.left.value + title.right.value) / 2 - (root.right.value - root.left.value) / 2
    }
}
