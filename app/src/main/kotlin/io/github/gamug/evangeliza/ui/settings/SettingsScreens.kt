package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.domain.reading.GetPreviewPassage
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.ui.navigation.AjustesScreens

/** The Ajustes screens over [container]. */
@Composable
fun rememberAjustesScreens(container: AppContainer): AjustesScreens = remember(container) {
    object : AjustesScreens {
        @Composable
        override fun Root(onOpenReading: () -> Unit) {
            SettingsScreen(onOpenReading)
        }

        @Composable
        override fun Reading(onBack: () -> Unit, @StringRes backLabel: Int) {
            val viewModel = viewModel {
                ReadingSettingsViewModel(
                    preferences = container.readingPreferences,
                    getPreview = GetPreviewPassage(
                        container.readingRepository,
                        ResolveReadingVersion(container.readingRepository, container.activeVersion)
                    )
                )
            }
            val style by viewModel.style.collectAsStateWithLifecycle()
            val preview by viewModel.preview.collectAsStateWithLifecycle()
            ReadingSettingsScreen(
                state = ReadingSettingsState(style, preview),
                backLabel = backLabel,
                actions = ReadingSettingsActions(
                    onBack = onBack,
                    onTheme = viewModel::chooseTheme,
                    onSmaller = viewModel::smaller,
                    onLarger = viewModel::larger,
                    onSpacing = viewModel::chooseSpacing,
                    onRetry = viewModel::retry
                ),
                saveFailed = viewModel.saveFailed
            )
        }
    }
}
