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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ubeat.app.model.EditorMode
import com.ubeat.app.model.InstrumentCategory
import com.ubeat.app.model.InstrumentLoop
import com.ubeat.app.model.MusicalScale
import com.ubeat.app.model.VocalPreset
import com.ubeat.app.model.isBlackKey
import com.ubeat.app.model.midiNoteName

@Composable
fun DualEditorScreen(
    loop: InstrumentLoop,
    editorMode: EditorMode,
    bpm: Int,
    isPlaying: Boolean,
    currentStep: Int,
    selectedScale: MusicalScale,
    noteDurationSteps: Int,
    audioStatusLabel: String,
    onEditorModeChanged: (EditorMode) -> Unit,
    onStepCountChanged: (Int) -> Unit,
    onToggleStep: (lane: Int, step: Int) -> Unit,
    onTogglePianoNote: (midiNote: Int, startStep: Int) -> Unit,
    onPreviewMidiNote: (midiNote: Int, lane: Int) -> Unit,
    onVolumeChanged: (Float) -> Unit,
    onBpmChanged: (Int) -> Unit,
    onScaleSelected: (MusicalScale) -> Unit,
    onNoteDurationChanged: (Int) -> Unit,
    onClearLoop: () -> Unit,
    onTogglePlayStop: () -> Unit,
    onChangeInstrument: () -> Unit,
    onGoToTimeline: () -> Unit,
    isRecordingVoice: Boolean = false,
    recordingAmplitude: Float = 0f,
    recordingSeconds: Int = 0,
    hasRecordedVocal: Boolean = false,
    activeVocalPreset: VocalPreset = VocalPreset.NONE,
    voiceStatusMessage: String? = null,
    onStartVoiceRecording: () -> Unit = {},
    onStopVoiceRecording: () -> Unit = {},
    onPreviewVocalTake: () -> Unit = {},
    onSelectVocalPreset: (VocalPreset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Barra de contexto superior
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = loop.instrument.displayName,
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                IconButton(
                    onClick = onClearLoop,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Limpiar loop",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Conmutador visible de dos pestañas: Cuadritos / Piano Roll
        EditorModeSwitcher(
            currentMode = editorMode,
            onModeSelected = onEditorModeChanged
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Control compacto de volumen del instrumento
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Volumen",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = loop.volume,
                onValueChange = onVolumeChanged,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(loop.volume * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(38.dp),
                textAlign = TextAlign.End
            )
        }

        if (loop.instrument == InstrumentCategory.VOCALS) {
            VoiceStudioSection(
                isRecording = isRecordingVoice,
                recordingAmplitude = recordingAmplitude,
                recordingSeconds = recordingSeconds,
                hasRecordedTake = hasRecordedVocal,
                activePreset = activeVocalPreset,
                statusMessage = voiceStatusMessage,
                onStartRecording = onStartVoiceRecording,
                onStopRecording = onStopVoiceRecording,
                onPreviewTake = onPreviewVocalTake,
                onSelectPreset = onSelectVocalPreset,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Área principal del editor
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (editorMode) {
                EditorMode.STEP_SEQUENCER -> StepSequencerEditor(
                    loop = loop,
                    currentStep = currentStep,
                    onStepCountChange = onStepCountChanged,
                    onToggleStep = onToggleStep,
                    onPreviewLane = { lane -> onPreviewMidiNote(60, lane) }
                )

                EditorMode.PIANO_ROLL -> PianoRollEditor(
                    loop = loop,
                    currentStep = currentStep,
                    selectedScale = selectedScale,
                    noteDurationSteps = noteDurationSteps,
                    onScaleSelected = onScaleSelected,
                    onNoteDurationChanged = onNoteDurationChanged,
                    onTogglePianoNote = onTogglePianoNote,
                    onPreviewKey = { midi -> onPreviewMidiNote(midi, 0) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Barra inferior de transporte real
        TransportBar(
            bpm = bpm,
            isPlaying = isPlaying,
            onBpmChanged = onBpmChanged,
            onTogglePlay = onTogglePlayStop,
            onGoToTimeline = onGoToTimeline
        )
        Spacer(modifier = Modifier.height(10.dp))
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
                        modifier = Modifier.padding(vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepSequencerEditor(
    loop: InstrumentLoop,
    currentStep: Int,
    onStepCountChange: (Int) -> Unit,
    onToggleStep: (lane: Int, step: Int) -> Unit,
    onPreviewLane: (lane: Int) -> Unit
) {
    val laneLabels = loop.instrument.stepLaneLabels()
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
                        val active = loop.stepCount == count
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
                laneLabels.forEachIndexed { rowIndex, label ->
                    val activeSet = loop.activeSteps[rowIndex].orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onPreviewLane(rowIndex) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(horizontalScroll),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (step in 0 until loop.stepCount) {
                                val isActive = step in activeSet
                                val isCurrentPlayhead = currentStep == step
                                val isBeatStart = step % 4 == 0
                                val activeColor = if (rowIndex % 2 == 1) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                                val inactiveBg = when {
                                    isCurrentPlayhead -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    isBeatStart -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> MaterialTheme.colorScheme.background
                                }
                                val borderColor = when {
                                    isCurrentPlayhead -> MaterialTheme.colorScheme.secondary
                                    isActive -> activeColor
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 36.dp, height = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isActive) activeColor else inactiveBg)
                                        .border(
                                            width = if (isCurrentPlayhead) 2.dp else 1.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onToggleStep(rowIndex, step) },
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
private fun PianoRollEditor(
    loop: InstrumentLoop,
    currentStep: Int,
    selectedScale: MusicalScale,
    noteDurationSteps: Int,
    onScaleSelected: (MusicalScale) -> Unit,
    onNoteDurationChanged: (Int) -> Unit,
    onTogglePianoNote: (midiNote: Int, startStep: Int) -> Unit,
    onPreviewKey: (midiNote: Int) -> Unit
) {
    val midiRows = loop.instrument.pianoRollMidiNotesDescending()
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
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Selector de escala y duración de nota
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MusicalScale.entries.forEach { scale ->
                    val active = scale == selectedScale
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onScaleSelected(scale) }
                    ) {
                        Text(
                            text = scale.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                listOf(1, 2, 4).forEach { dur ->
                    val active = noteDurationSteps == dur
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onNoteDurationChanged(dur) }
                    ) {
                        Text(
                            text = "${dur}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                midiRows.forEach { midiNote ->
                    val sharp = isBlackKey(midiNote)
                    val inScale = selectedScale.containsMidi(midiNote)
                    val rowNotes = loop.pianoNotes.filter { it.midiNote == midiNote }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(52.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onPreviewKey(midiNote) },
                            shape = RoundedCornerShape(6.dp),
                            color = when {
                                sharp -> MaterialTheme.colorScheme.onSurface
                                inScale -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = midiNoteName(midiNote),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sharp) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(horizontalScroll),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (step in 0 until loop.stepCount) {
                                val noteCovering = rowNotes.firstOrNull {
                                    step in it.startStep until (it.startStep + it.durationSteps)
                                }
                                val isNoteHead = noteCovering?.startStep == step
                                val isPlayhead = currentStep == step

                                val cellBg = when {
                                    noteCovering != null -> MaterialTheme.colorScheme.primary
                                    isPlayhead -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                    !inScale -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    sharp -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    else -> MaterialTheme.colorScheme.background
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 26.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cellBg)
                                        .border(
                                            width = if (isPlayhead) 1.5.dp else 1.dp,
                                            color = when {
                                                isPlayhead -> MaterialTheme.colorScheme.secondary
                                                noteCovering != null -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable {
                                            val targetStart = noteCovering?.startStep ?: step
                                            onTogglePianoNote(midiNote, targetStart)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isNoteHead) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onPrimary)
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
private fun TransportBar(
    bpm: Int,
    isPlaying: Boolean,
    onBpmChanged: (Int) -> Unit,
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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onTogglePlay,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Detener" else "Reproducir"
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = if (isPlaying) "Stop" else "Play")
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = { onBpmChanged(bpm - 5) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Bajar BPM",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "$bpm BPM",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { onBpmChanged(bpm + 5) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Subir BPM",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onGoToTimeline,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewTimeline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Timeline")
            }
        }
    }
}
