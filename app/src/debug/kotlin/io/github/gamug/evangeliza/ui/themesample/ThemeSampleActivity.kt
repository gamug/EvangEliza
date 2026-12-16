package io.github.gamug.evangeliza.ui.themesample

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.gamug.evangeliza.ui.theme.AppTheme
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.ReaderFontSize
import io.github.gamug.evangeliza.ui.theme.ReaderLineHeight

/** Debug-only screen to check the theme tokens and fonts on a device. */
class ThemeSampleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var theme by rememberSaveable { mutableStateOf(AppTheme.Default) }
            var size by rememberSaveable { mutableStateOf(ReaderFontSize.Default) }
            var lineHeight by rememberSaveable { mutableStateOf(ReaderLineHeight.Default) }
            LaunchedEffect(theme) { applySystemBars(theme) }
            EvangelizaTheme(theme = theme) {
                ThemeSampleScreen(
                    selection = SampleSelection(theme, size, lineHeight),
                    onSelectionChange = {
                        theme = it.theme
                        size = it.size
                        lineHeight = it.lineHeight
                    }
                )
            }
        }
    }

    private fun applySystemBars(theme: AppTheme) {
        val style = if (theme.isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
