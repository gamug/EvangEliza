package io.github.gamug.evangeliza.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.settings.ReadingPreferences
import io.github.gamug.evangeliza.domain.settings.ReadingStyle
import io.github.gamug.evangeliza.domain.settings.SettingKey
import io.github.gamug.evangeliza.domain.settings.SettingsRepository
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeSettingsRepository
import io.github.gamug.evangeliza.ui.reader.quietLogger
import io.github.gamug.evangeliza.ui.reader.twoChapterRepository
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.darkColors
import io.github.gamug.evangeliza.ui.theme.sepiaColors
import io.github.gamug.evangeliza.ui.theme.toAppTheme
import io.github.gamug.evangeliza.ui.theme.toReaderType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** A store that can be made to fail its writes. */
private class SwitchableSettings(private val inner: SettingsRepository) : SettingsRepository {
    var failWrites = false

    override suspend fun <T> get(key: SettingKey<T>): T? = inner.get(key)

    override suspend fun <T> set(key: SettingKey<T>, value: T) {
        if (failWrites) throw DomainException(ErrorCode.STORAGE, "write failed")
        inner.set(key, value)
    }
}

/** S-19 with its real view model, over memory. */
class ReadingSettingsScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val settings = SwitchableSettings(FakeSettingsRepository())
    private val container = FakeAppContainer(
        readingRepository = twoChapterRepository(),
        readingPreferences = ReadingPreferences(settings, quietLogger())
    )
    private var background = Color.Unspecified

    @Before
    fun setUp() {
        runBlocking { container.readingPreferences.load() }
        composeRule.setContent {
            val style by container.readingPreferences.style.collectAsStateWithLifecycle()
            val current = style ?: ReadingStyle.Default
            EvangelizaTheme(current.theme.toAppTheme(), current.toReaderType()) {
                background = EvangelizaTheme.colors.bg
                rememberAjustesScreens(container).Reading(
                    onBack = {},
                    backLabel = R.string.settings_back
                )
            }
        }
    }

    private fun clickTag(tag: String) {
        composeRule.onNodeWithTag(tag).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun sepiaIsSelectedAndAppliedAtOnce() {
        composeRule.onNodeWithTag(THEME_CHOICE_TAG_PREFIX + "light").assertIsSelected()

        clickTag(THEME_CHOICE_TAG_PREFIX + "sepia")

        composeRule.onNodeWithTag(THEME_CHOICE_TAG_PREFIX + "sepia").assertIsSelected()
        composeRule.onNodeWithTag(THEME_CHOICE_TAG_PREFIX + "light").assertIsNotSelected()
        assertEquals(sepiaColors.bg, background)
    }

    @Test
    fun darkAppliesItsColors() {
        clickTag(THEME_CHOICE_TAG_PREFIX + "dark")

        assertEquals(darkColors.bg, background)
    }

    @Test
    fun largerMovesToStepFiveOfSeven() {
        composeRule.onNodeWithText("Paso 4 de 7").assertExists()

        clickTag(STEP_LARGER_TAG)

        composeRule.onNodeWithText("Paso 5 de 7").assertExists()
    }

    @Test
    fun theButtonAtEachEndIsDisabled() {
        repeat(3) { clickTag(STEP_SMALLER_TAG) }

        composeRule.onNodeWithText("Paso 1 de 7").assertExists()
        composeRule.onNodeWithTag(STEP_SMALLER_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(STEP_LARGER_TAG).assertIsEnabled()

        repeat(6) { clickTag(STEP_LARGER_TAG) }

        composeRule.onNodeWithText("Paso 7 de 7").assertExists()
        composeRule.onNodeWithTag(STEP_LARGER_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(STEP_SMALLER_TAG).assertIsEnabled()
    }

    @Test
    fun theButtonsHaveTheirLabels() {
        composeRule.onNodeWithContentDescription("Reducir la letra").assertExists()
        composeRule.onNodeWithContentDescription("Aumentar la letra").assertExists()
    }

    @Test
    fun wideSpacingIsSelected() {
        composeRule.onNodeWithTag(SPACING_TAG_PREFIX + "normal").assertIsSelected()

        clickTag(SPACING_TAG_PREFIX + "wide")

        composeRule.onNodeWithTag(SPACING_TAG_PREFIX + "wide").assertIsSelected()
        composeRule.onNodeWithTag(SPACING_TAG_PREFIX + "normal").assertIsNotSelected()
    }

    @Test
    fun theBackButtonUsesTheLabelItWasGiven() {
        composeRule.onNodeWithContentDescription("Volver a Ajustes").assertExists()
    }

    @Test
    fun thePreviewNamesTheChapterAndTheVersion() {
        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(READING_PREVIEW_TAG).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Génesis 1:1-2", substring = true).assertExists()
    }

    @Test
    fun aFailedSaveKeepsTheOldChoiceAndOffersRetry() {
        settings.failWrites = true

        clickTag(THEME_CHOICE_TAG_PREFIX + "dark")

        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) {
            composeRule.onAllNodesWithText("No se pudo guardar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(THEME_CHOICE_TAG_PREFIX + "light").assertIsSelected()
        composeRule.onNodeWithTag(THEME_CHOICE_TAG_PREFIX + "dark").assertIsNotSelected()

        settings.failWrites = false
        composeRule.onNodeWithText("Reintentar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(THEME_CHOICE_TAG_PREFIX + "dark").assertIsSelected()
    }

    private companion object {
        const val WAIT_MILLIS = 5_000L
    }
}
