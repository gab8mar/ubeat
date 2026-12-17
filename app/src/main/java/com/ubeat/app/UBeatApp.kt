package com.ubeat.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ubeat.app.audio.AudioController
import com.ubeat.app.model.EditorMode
import com.ubeat.app.model.InstrumentCategory
import com.ubeat.app.ui.components.UBeatWordmark
import com.ubeat.app.ui.navigation.UbeatNavHost
import com.ubeat.app.ui.navigation.UbeatTab
import com.ubeat.app.ui.theme.ThemeMode
import com.ubeat.app.ui.theme.UBeatTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UBeatApp(
    audioController: AudioController,
    themeMode: ThemeMode,
    onCycleThemeMode: () -> Unit
) {
    val audioReady by audioController.isReady.collectAsState()
    val backendLabel by audioController.backendLabel.collectAsState()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    var selectedInstrumentId by rememberSaveable { mutableStateOf(InstrumentCategory.DRUMS.id) }
    var editorModeName by rememberSaveable { mutableStateOf(EditorMode.STEP_SEQUENCER.name) }

    val selectedInstrument = InstrumentCategory.fromId(selectedInstrumentId)
    val editorMode = EditorMode.entries.firstOrNull { it.name == editorModeName }
        ?: EditorMode.STEP_SEQUENCER

    val navigateToTab: (UbeatTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    UBeatTheme(themeMode = themeMode) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { UBeatWordmark() },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    actions = {
                        val (icon, labelRes) = when (themeMode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto to R.string.theme_mode_system
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode to R.string.theme_mode_light
                            ThemeMode.DARK -> Icons.Rounded.DarkMode to R.string.theme_mode_dark
                        }
                        IconButton(onClick = onCycleThemeMode) {
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(id = labelRes),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    UbeatTab.entries.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == tab.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = stringResource(id = tab.labelRes)
                                )
                            },
                            label = {
                                Text(text = stringResource(id = tab.labelRes))
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            UbeatNavHost(
                navController = navController,
                audioController = audioController,
                audioStatusLabel = if (audioReady) "$backendLabel listo" else "Cargando audio...",
                selectedInstrument = selectedInstrument,
                editorMode = editorMode,
                onInstrumentSelected = { instrument ->
                    selectedInstrumentId = instrument.id
                    editorModeName = instrument.defaultEditorMode.name
                    audioController.previewInstrument(instrument)
                },
                onEditorModeChanged = { mode ->
                    editorModeName = mode.name
                },
                onNavigateToTab = navigateToTab,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
