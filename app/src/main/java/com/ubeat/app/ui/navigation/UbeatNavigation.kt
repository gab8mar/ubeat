package com.ubeat.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.ubeat.app.R
import com.ubeat.app.UbeatViewModel
import com.ubeat.app.ui.screens.DualEditorScreen
import com.ubeat.app.ui.screens.InstrumentSelectorScreen
import com.ubeat.app.ui.screens.TimelineScreen

enum class UbeatTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    SELECTOR(
        route = "selector",
        labelRes = R.string.nav_selector,
        icon = Icons.Rounded.LibraryMusic
    ),
    EDITOR(
        route = "editor",
        labelRes = R.string.nav_editor,
        icon = Icons.Rounded.GridView
    ),
    TIMELINE(
        route = "timeline",
        labelRes = R.string.nav_timeline,
        icon = Icons.Rounded.ViewTimeline
    )
}

@Composable
fun UbeatNavHost(
    navController: NavHostController,
    viewModel: UbeatViewModel,
    onNavigateToTab: (UbeatTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentStep by viewModel.currentStep.collectAsState()
    val audioReady by viewModel.audioReady.collectAsState()
    val backendLabel by viewModel.backendLabel.collectAsState()

    val audioStatusLabel = if (audioReady) "$backendLabel listo" else "Cargando audio..."
    val activeInstruments = uiState.loopsByInstrument
        .filterValues { it.hasContent() }
        .keys

    NavHost(
        navController = navController,
        startDestination = UbeatTab.SELECTOR.route,
        modifier = modifier
    ) {
        composable(UbeatTab.SELECTOR.route) {
            InstrumentSelectorScreen(
                selectedInstrument = uiState.selectedInstrument,
                activeInstruments = activeInstruments,
                onPreviewInstrument = viewModel::previewInstrument,
                onInstrumentSelected = { instrument ->
                    viewModel.selectInstrument(instrument)
                    onNavigateToTab(UbeatTab.EDITOR)
                }
            )
        }
        composable(UbeatTab.EDITOR.route) {
            DualEditorScreen(
                loop = uiState.currentLoop,
                editorMode = uiState.editorMode,
                bpm = uiState.bpm,
                isPlaying = isPlaying,
                currentStep = currentStep,
                selectedScale = uiState.selectedScale,
                noteDurationSteps = uiState.noteDurationSteps,
                audioStatusLabel = audioStatusLabel,
                onEditorModeChanged = viewModel::setEditorMode,
                onStepCountChanged = viewModel::setStepCount,
                onToggleStep = viewModel::toggleStep,
                onTogglePianoNote = viewModel::togglePianoNote,
                onPreviewMidiNote = viewModel::previewMidiNote,
                onVolumeChanged = viewModel::setInstrumentVolume,
                onBpmChanged = viewModel::setBpm,
                onScaleSelected = viewModel::selectScale,
                onNoteDurationChanged = viewModel::setNoteDurationSteps,
                onClearLoop = viewModel::clearCurrentLoop,
                onTogglePlayStop = viewModel::togglePlayStop,
                onChangeInstrument = { onNavigateToTab(UbeatTab.SELECTOR) },
                onGoToTimeline = { onNavigateToTab(UbeatTab.TIMELINE) }
            )
        }
        composable(UbeatTab.TIMELINE.route) {
            TimelineScreen(
                onAddInstrumentClick = { onNavigateToTab(UbeatTab.SELECTOR) }
            )
        }
    }
}
