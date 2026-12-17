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
import com.ubeat.app.audio.PlaybackSource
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
    onOpenSoundLibrary: () -> Unit,
    onOpenExportDialog: () -> Unit,
    onNavigateToTab: (UbeatTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val recentProjects by viewModel.recentProjects.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playbackSource by viewModel.playbackSource.collectAsState()
    val currentStep by viewModel.currentStep.collectAsState()
    val audioReady by viewModel.audioReady.collectAsState()
    val backendLabel by viewModel.backendLabel.collectAsState()
    val isRecordingVoice by viewModel.isRecordingVoice.collectAsState()
    val recordingAmplitude by viewModel.recordingAmplitude.collectAsState()
    val recordingSeconds by viewModel.recordingSeconds.collectAsState()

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
                currentProjectId = uiState.projectId,
                recentProjects = recentProjects,
                onPreviewInstrument = viewModel::previewInstrument,
                onInstrumentSelected = { instrument ->
                    viewModel.selectInstrument(instrument)
                    onNavigateToTab(UbeatTab.EDITOR)
                },
                onOpenProject = { projectId ->
                    viewModel.openProject(projectId)
                    onNavigateToTab(UbeatTab.TIMELINE)
                },
                onCreateNewProject = {
                    viewModel.createNewProject("Beat ${recentProjects.size + 1}")
                    onNavigateToTab(UbeatTab.TIMELINE)
                },
                onOpenSoundLibrary = onOpenSoundLibrary
            )
        }
        composable(UbeatTab.EDITOR.route) {
            DualEditorScreen(
                loop = uiState.currentLoop,
                editorMode = uiState.editorMode,
                bpm = uiState.bpm,
                isPlaying = isPlaying && playbackSource == PlaybackSource.LOOP_EDITOR,
                currentStep = if (playbackSource == PlaybackSource.LOOP_EDITOR) currentStep else -1,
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
                onTogglePlayStop = viewModel::toggleEditorPlayStop,
                onChangeInstrument = { onNavigateToTab(UbeatTab.SELECTOR) },
                onGoToTimeline = { onNavigateToTab(UbeatTab.TIMELINE) },
                isRecordingVoice = isRecordingVoice,
                recordingAmplitude = recordingAmplitude,
                recordingSeconds = recordingSeconds,
                hasRecordedVocal = !uiState.vocalFilePath.isNullOrBlank(),
                activeVocalPreset = uiState.activeVocalPreset,
                voiceStatusMessage = uiState.voiceStatusMessage,
                onStartVoiceRecording = viewModel::startVoiceRecording,
                onStopVoiceRecording = viewModel::stopVoiceRecording,
                onPreviewVocalTake = viewModel::previewVocalTake,
                onSelectVocalPreset = viewModel::selectVocalPreset
            )
        }
        composable(UbeatTab.TIMELINE.route) {
            TimelineScreen(
                projectName = uiState.projectName,
                projectId = uiState.projectId,
                bpm = uiState.bpm,
                tracks = uiState.timelineTracks,
                recentProjects = recentProjects,
                isPlayingTimeline = isPlaying && playbackSource == PlaybackSource.TIMELINE,
                timelineStep = if (playbackSource == PlaybackSource.TIMELINE) currentStep else -1,
                onToggleMute = viewModel::toggleTrackMute,
                onToggleSolo = viewModel::toggleTrackSolo,
                onAddBlock = viewModel::addTimelineBlock,
                onMoveBlock = viewModel::moveTimelineBlock,
                onDuplicateBlock = viewModel::duplicateTimelineBlock,
                onRemoveBlock = viewModel::removeTimelineBlock,
                onEditTrackInstrument = { instrument ->
                    viewModel.selectInstrument(instrument)
                    onNavigateToTab(UbeatTab.EDITOR)
                },
                onTogglePlayStop = viewModel::toggleTimelinePlayStop,
                onRenameProject = viewModel::renameCurrentProject,
                onCreateProject = viewModel::createNewProject,
                onOpenProject = viewModel::openProject,
                onDeleteProject = viewModel::deleteProject,
                onAddInstrumentClick = { onNavigateToTab(UbeatTab.SELECTOR) },
                onExportMp3Click = onOpenExportDialog
            )
        }
    }
}
