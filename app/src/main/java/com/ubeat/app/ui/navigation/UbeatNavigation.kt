package com.ubeat.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.ubeat.app.R
import com.ubeat.app.audio.AudioController
import com.ubeat.app.model.EditorMode
import com.ubeat.app.model.InstrumentCategory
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
    audioController: AudioController,
    audioStatusLabel: String,
    selectedInstrument: InstrumentCategory,
    editorMode: EditorMode,
    onInstrumentSelected: (InstrumentCategory) -> Unit,
    onEditorModeChanged: (EditorMode) -> Unit,
    onNavigateToTab: (UbeatTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = UbeatTab.SELECTOR.route,
        modifier = modifier
    ) {
        composable(UbeatTab.SELECTOR.route) {
            InstrumentSelectorScreen(
                selectedInstrument = selectedInstrument,
                onPreviewInstrument = { instrument ->
                    audioController.previewInstrument(instrument)
                },
                onInstrumentSelected = { instrument ->
                    onInstrumentSelected(instrument)
                    onNavigateToTab(UbeatTab.EDITOR)
                }
            )
        }
        composable(UbeatTab.EDITOR.route) {
            DualEditorScreen(
                selectedInstrument = selectedInstrument,
                editorMode = editorMode,
                audioStatusLabel = audioStatusLabel,
                onTriggerPreviewNote = { midiNote, lane ->
                    audioController.trigger(
                        category = selectedInstrument,
                        midiNote = midiNote,
                        velocity = 0.9f,
                        lane = lane
                    )
                },
                onEditorModeChanged = onEditorModeChanged,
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
