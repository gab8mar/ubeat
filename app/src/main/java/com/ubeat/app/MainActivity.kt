package com.ubeat.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ubeat.app.audio.AudioController
import com.ubeat.app.ui.theme.ThemeMode
import com.ubeat.app.ui.theme.isDarkTheme

class MainActivity : ComponentActivity() {

    private val audioController = AudioController()
    private val viewModel: UbeatViewModel by viewModels {
        UbeatViewModel.Factory(applicationContext, audioController)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> audioController.start(applicationContext)
                    Lifecycle.Event.ON_STOP -> {
                        viewModel.stopPlayback()
                        audioController.stop()
                    }
                    else -> Unit
                }
            }
        )

        setContent {
            var themeModeName by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM.name) }
            val themeMode = ThemeMode.entries.firstOrNull { it.name == themeModeName }
                ?: ThemeMode.SYSTEM
            val darkTheme = isDarkTheme(themeMode)

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.argb(0xE6, 0xFF, 0xFF, 0xFF),
                        Color.argb(0x80, 0x0B, 0x11, 0x20)
                    ) { darkTheme }
                )
                onDispose {}
            }

            UBeatApp(
                viewModel = viewModel,
                themeMode = themeMode,
                onCycleThemeMode = {
                    themeModeName = themeMode.next().name
                }
            )
        }
    }
}
