package io.github.gamug.evangeliza.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.gamug.evangeliza.EvangelizaApp
import io.github.gamug.evangeliza.ui.charlar.rememberCharlarScreens
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.AppTheme
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.toAppTheme
import io.github.gamug.evangeliza.ui.theme.toReaderType
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBars(AppTheme.Default)
        val container = (application as EvangelizaApp).container
        lifecycleScope.launch { container.readingPreferences.load() }
        setContent {
            // Nothing is drawn until the stored style is known, so the theme never flips.
            val style by container.readingPreferences.style.collectAsStateWithLifecycle()
            style?.let { current ->
                val theme = current.theme.toAppTheme()
                LaunchedEffect(theme) { applySystemBars(theme) }
                EvangelizaTheme(theme = theme, reader = current.toReaderType()) {
                    AppRoot(
                        bibleImport = container.bibleImport,
                        tabsCard = container.tabsCard,
                        onShellShown = container.semanticSearch::start,
                        shell = { fromFirstRun ->
                            AppShell(
                                leerScreens = rememberReaderScreens(container, fromFirstRun),
                                otherScreens = OtherTabScreens(
                                    charlar = rememberCharlarScreens(container),
                                    ajustes = rememberAjustesScreens(container)
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}
