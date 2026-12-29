package io.github.gamug.evangeliza.ui.charlar

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.ui.navigation.CharlarNavigation
import io.github.gamug.evangeliza.ui.navigation.CharlarScreens

/** The Charlar screen over [container]; the chat belongs to the navigation entry, so it survives a change of tab. */
@Composable
fun rememberCharlarScreens(container: AppContainer): CharlarScreens = remember(container) {
    object : CharlarScreens {
        @Composable
        override fun Chat(navigation: CharlarNavigation) {
            CharlarRoute(container, navigation)
        }
    }
}

@Composable
private fun CharlarRoute(container: AppContainer, navigation: CharlarNavigation) {
    val viewModel = viewModel {
        CharlarViewModel(
            router = container.effortRouting,
            resolveVersion = ResolveReadingVersion(
                container.readingRepository,
                container.activeVersion
            ),
            activeVersion = container.activeVersion,
            vectorDownloads = container.vectorDownloads,
            aiNotice = container.aiNotice,
            display = BuscarDisplay(
                timing = BuscarTiming(container.debugDiagnostics, container.logger)
            )
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val arrival by navigation.arrivals.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    var announcement by remember { mutableStateOf("") }
    val shell by rememberUpdatedState(navigation)
    val resources = LocalResources.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CharlarEvent.OpenPassage -> shell.openPassage(event.link)

                is CharlarEvent.FocusField -> {
                    focus.requestFocus()
                    keyboard?.show()
                }

                else -> announcement = event.announcementText(resources)
            }
        }
    }
    LaunchedEffect(arrival) {
        arrival?.let {
            viewModel.arrive(it)
            shell.onArrivalHandled()
        }
    }
    val actions = rememberActions(viewModel, navigation.openSearchSettings)
    CharlarScreen(state, actions, announcement = announcement, fieldFocus = focus)
}

/** What a screen reader hears for an event; an answer that is awaited clears what was said before. */
private fun CharlarEvent.announcementText(resources: Resources): String = when (this) {
    is CharlarEvent.ModeAnnounced -> resources.getString(
        R.string.charlar_mode_announce,
        resources.getString(mode.labelRes)
    )

    is CharlarEvent.DownloadAnnounced -> announcement.text(resources)

    is CharlarEvent.AnswerReady -> resources.getString(R.string.charlar_answer_ready)

    else -> ""
}

@Composable
private fun rememberActions(
    viewModel: CharlarViewModel,
    openSearchSettings: (() -> Unit)?
): CharlarActions = remember(viewModel, openSearchSettings) {
    CharlarActions(
        onDraftChange = viewModel::onDraftChange,
        onSubmit = viewModel::submit,
        onSelectMode = viewModel::selectMode,
        onOpenPassage = viewModel::openPassage,
        banner = BannerActions(
            viewModel::useBuscar,
            viewModel::retry,
            DownloadActions(
                viewModel.download::download,
                viewModel.download::pause,
                viewModel.download::cancel,
                viewModel.download::dismiss
            ),
            onAcknowledgeNotice = viewModel::acknowledgeNotice
        ),
        onOpenSearchSettings = openSearchSettings
    )
}
