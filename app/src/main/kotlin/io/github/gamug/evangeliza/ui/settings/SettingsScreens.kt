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
        override fun Root(
            onOpenVersions: () -> Unit,
            onOpenReading: () -> Unit,
            onOpenAi: () -> Unit,
            onOpenPrivacy: () -> Unit
        ) {
            SettingsScreen(onOpenVersions, onOpenReading, onOpenAi, onOpenPrivacy)
        }

        @Composable
        override fun Versions(onBack: () -> Unit) {
            val viewModel = viewModel {
                VersionsViewModel(
                    useCases = VersionsUseCases(
                        container.readingRepository,
                        container.versionRepository,
                        container.activeVersion,
                        container.readingProgress,
                        container.logger
                    ),
                    timing = SwitchTiming(container.debugDiagnostics, container.logger)
                )
            }
            val state by viewModel.state.collectAsStateWithLifecycle()
            VersionsScreen(
                state = state,
                actions = VersionsActions(
                    onBack = onBack,
                    onSelect = viewModel::select,
                    onRetry = viewModel::retry,
                    onReload = viewModel::reload,
                    onConfirm = viewModel::confirm,
                    onDismiss = viewModel::dismissDialog
                ),
                notices = viewModel.notices
            )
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

        @Composable
        override fun Ai(onBack: () -> Unit, @StringRes backLabel: Int, keyRejected: Boolean) {
            val viewModel = viewModel {
                AiSettingsViewModel(
                    selection = container.providerSelection,
                    keys = container.providerKeys,
                    dispatchers = container.dispatchers,
                    logger = container.logger,
                    keyRejected = keyRejected
                )
            }
            AiSettingsRoute(viewModel, onBack, backLabel, focusKey = keyRejected)
        }

        @Composable
        override fun Privacy(onBack: () -> Unit) {
            val viewModel = viewModel {
                PrivacySettingsViewModel(
                    chats = container.chats,
                    saved = container.savedChats,
                    history = container.historySetting
                )
            }
            PrivacySettingsRoute(viewModel, onBack)
        }
    }
}
