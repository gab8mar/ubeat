package com.ubeat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ubeat.app.model.EditorMode
import com.ubeat.app.model.InstrumentCategory

private val StepLaneLabels = listOf("Golpe 1", "Golpe 2", "Golpe 3", "Golpe 4")
private val PianoNotes = listOf(
    "C5" to false,
    "B4" to false,
    "A#4" to true,
    "A4" to false,
    "G#4" to true,
    "G4" to false,
    "F#4" to true,
    "F4" to false,
    "E4" to false,
    "D#4" to true,
    "D4" to false,
    "C#4" to true,
    "C4" to false
)

@Composable
fun DualEditorScreen(
    selectedInstrument: InstrumentCategory,
    editorMode: EditorMode,
    audioStatusLabel: String,
    onTriggerPreviewNote: (midiNote: Int, lane: Int) -> Unit,
    onEditorModeChanged: (EditorMode) -> Unit,
    onChangeInstrument: () -> Unit,
    onGoToTimeline: () -> Unit,
    modifier: Modifier = Modifier
) {
    var stepCount by remember { mutableIntStateOf(16) }
    var isPlayingPreview by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Barra de contexto superior
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = selectedInstrument.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                TextButton(
                    onClick = onChangeInstrument,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Cambiar")
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = audioStatusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Conmutador visible de dos pestañas: Cuadritos / Piano Roll
        EditorModeSwitcher(
            currentMode = editorMode,
            onModeSelected = onEditorModeChanged
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Área principal del editor
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (editorMode) {
                EditorMode.STEP_SEQUENCER -> StepSequencerPreview(
                    stepCount = stepCount,
                    onStepCountChange = { stepCount = it },
                    onStepActivated = { lane ->
                        onTriggerPreviewNote(60, lane)
                    }
                )

                EditorMode.PIANO_ROLL -> PianoRollPreview(
                    onNotePreview = { midiNote ->
                        onTriggerPreviewNote(midiNote, 0)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Barra inferior de transporte
        TransportBar(
            isPlaying = isPlayingPreview,
            onTogglePlay = { isPlayingPreview = !isPlayingPreview },
            onGoToTimeline = onGoToTimeline
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun EditorModeSwitcher(
    currentMode: EditorMode,
    onModeSelected: (EditorMode) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EditorMode.entries.forEach { mode ->
                val selected = mode == currentMode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onModeSelected(mode) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepSequencerPreview(
    stepCount: Int,
    onStepCountChange: (Int) -> Unit,
    onStepActivated: (Int) -> Unit
) {
    val grid = remember {
        mutableStateListOf<MutableList<Boolean>>().apply {
            repeat(StepLaneLabels.size) { row ->
                add(
                    MutableList(32) { col ->
                        when (row) {
                            0 -> col % 4 == 0
                            1 -> col % 8 == 4
                            2 -> col % 2 == 0
                            else -> false
                        }
                    }
                )
            }
        }
    }
    val horizontalScroll = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rejilla de pasos",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(16, 32).forEach { count ->
                        val active = stepCount == count
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onStepCountChange(count) }
                        ) {
                            Text(
                                text = "$count pasos",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepLaneLabels.forEachIndexed { rowIndex, label ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(56.dp)
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(horizontalScroll),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (step in 0 until stepCount) {
                                val isActive = grid[rowIndex][step]
                                val isBeatStart = step % 4 == 0
                                val activeColor = if (rowIndex % 2 == 1) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                                val inactiveBg = if (isBeatStart) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.background
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isActive) activeColor else inactiveBg)
                                        .border(
                                            width = 1.dp,
                                            color = if (isActive) {
                                                activeColor
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            val next = !isActive
                                            grid[rowIndex][step] = next
                                            if (next) onStepActivated(rowIndex)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isBeatStart) {
                                        Text(
                                            text = "${step + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PianoRollPreview(
    onNotePreview: (Int) -> Unit
) {
    val activeNotes = remember {
        mutableStateListOf<MutableList<Boolean>>().apply {
            repeat(PianoNotes.size) { row ->
                add(
                    MutableList(16) { col ->
                        (row == 12 && col == 0) ||
                            (row == 8 && col == 4) ||
                            (row == 5 && col == 8) ||
                            (row == 0 && col == 12)
                    }
                )
            }
        }
    }
    val horizontalScroll = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Piano Roll táctil",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Escala: Do Mayor",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PianoNotes.forEachIndexed { rowIndex, (noteName, isSharp) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(52.dp)
                                .clickable {
                                    onNotePreview(72 - rowIndex)
                                },
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSharp) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = noteName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSharp) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(horizontalScroll),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (step in 0 until 16) {
                                val selected = activeNotes[rowIndex][step]
                                val cellBg = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    isSharp -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.background
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cellBg)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable {
                                            val next = !selected
                                            activeNotes[rowIndex][step] = next
                                            if (next) onNotePreview(72 - rowIndex)
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportBar(
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onGoToTimeline: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTogglePlay,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Detener" else "Reproducir"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = if (isPlaying) "Stop" else "Play")
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "120 BPM",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = onGoToTimeline,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewTimeline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Timeline")
            }
        }
    }
}
