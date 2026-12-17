package io.github.gamug.evangeliza.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import io.github.gamug.evangeliza.EvangelizaApp
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.theme.AppTheme
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The settings store will provide this later.
        val theme = AppTheme.Default
        applySystemBars(theme)
        val container = (application as EvangelizaApp).container
        setContent {
            EvangelizaTheme(theme = theme) {
                AppRoot(
                    bibleImport = container.bibleImport,
                    tabsCard = container.tabsCard,
                    shell = { fromFirstRun ->
                        AppShell(leerScreens = rememberReaderScreens(container, fromFirstRun))
                    }
                )
            }
        }
    }
}
