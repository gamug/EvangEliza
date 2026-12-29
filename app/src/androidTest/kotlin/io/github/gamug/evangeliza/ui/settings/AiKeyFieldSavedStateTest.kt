package io.github.gamug.evangeliza.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

/** The typed key never reaches the saved instance state (rotation, process death). */
class AiKeyFieldSavedStateTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theSavedStateOfTheFieldHoldsNoKey() {
        var registry: SaveableStateRegistry? = null
        composeRule.setContent {
            registry = LocalSaveableStateRegistry.current
            EvangelizaTheme {
                AiKeyField(
                    field = AiKeyFieldState(
                        FAKE_TYPED_KEY,
                        false,
                        true,
                        R.string.ai_field_hint_user
                    ),
                    actions = AiKeyActions({}, {}, {}, {}, {}, {}),
                    focusRequester = remember { FocusRequester() }
                )
            }
        }
        composeRule.waitForIdle()

        val saved = composeRule.runOnUiThread { registry?.performSave() }
        assertNotNull(saved)
        assertFalse(FAKE_TYPED_KEY in saved.toString())
    }
}
