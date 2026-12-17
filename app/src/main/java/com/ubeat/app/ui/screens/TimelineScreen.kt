package com.ubeat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ubeat.app.data.entity.ProjectEntity
import com.ubeat.app.model.InstrumentCategory
import com.ubeat.app.model.STEPS_PER_BAR
import com.ubeat.app.model.TIMELINE_BARS
import com.ubeat.app.model.TimelineTrack

private val BarWidth = 44.dp

@Composable
fun TimelineScreen(
    projectName: String,
    projectId: Long,
    bpm: Int,
    tracks: List<TimelineTrack>,
    recentProjects: List<ProjectEntity>,
    isPlayingTimeline: Boolean,
    timelineStep: Int,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onAddBlock: (trackNumber: Int, barIndex: Int) -> Unit,
    onMoveBlock: (trackNumber: Int, blockIndex: Int, deltaBars: Int) -> Unit,
    onDuplicateBlock: (trackNumber: Int, blockIndex: Int) -> Unit,
    onRemoveBlock: (trackNumber: Int, blockIndex: Int) -> Unit,
    onEditTrackInstrument: (InstrumentCategory) -> Unit,
    onTogglePlayStop: () -> Unit,
    onRenameProject: (String) -> Unit,
    onCreateProject: (String) -> Unit,
    onOpenProject: (Long) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onAddInstrumentClick: () -> Unit,
    onExportMp3Click: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasAnySolo = tracks.any { it.isSolo }
    val timelineScroll = rememberScrollState()
    val currentBar = if (timelineStep >= 0) timelineStep / STEPS_PER_BAR else -1

    var selectedBlock by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showProjectsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Cabecera de proyecto + botón Proyectos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showRenameDialog = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = projectName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Renombrar proyecto",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "Toca celdas para agregar bloques · $bpm BPM",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = { showProjectsDialog = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Proyectos")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Barra de acciones de bloque seleccionado
        selectedBlock?.let { (trackNum, blockIdx) ->
            val track = tracks.firstOrNull { it.number == trackNum }
            val block = track?.blocks?.getOrNull(blockIdx)
            if (track != null && block != null) {
                SelectedBlockActionBar(
                    trackName = track.instrument.displayName,
                    blockRange = block,
                    onMoveLeft = { onMoveBlock(trackNum, blockIdx, -1) },
                    onMoveRight = { onMoveBlock(trackNum, blockIdx, 1) },
                    onDuplicate = { onDuplicateBlock(trackNum, blockIdx) },
                    onDelete = {
                        onRemoveBlock(trackNum, blockIdx)
                        selectedBlock = null
                    },
                    onEditLoop = { onEditTrackInstrument(track.instrument) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                selectedBlock = null
            }
        }

        // Regla superior de compases
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pistas (${tracks.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(134.dp)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(timelineScroll),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (bar in 0 until TIMELINE_BARS) {
                    val isBarActive = bar == currentBar
                    Surface(
                        modifier = Modifier.width(BarWidth),
                        shape = RoundedCornerShape(6.dp),
                        color = if (isBarActive) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            Color.Transparent
                        }
                    ) {
                        Text(
                            text = "C${bar + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isBarActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isBarActive) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 10.dp)
        ) {
            items(
                items = tracks,
                key = { it.number }
            ) { track ->
                val isAudible = !track.isMuted && (!hasAnySolo || track.isSolo)
                TimelineTrackRow(
                    track = track,
                    isAudible = isAudible,
                    currentBar = currentBar,
                    selectedBlockIndex = if (selectedBlock?.first == track.number) selectedBlock?.second else null,
                    horizontalScrollState = timelineScroll,
                    onToggleMute = { onToggleMute(track.number) },
                    onToggleSolo = { onToggleSolo(track.number) },
                    onTrackTitleClick = { onEditTrackInstrument(track.instrument) },
                    onBarCellClick = { bar ->
                        val blockIdx = track.blocks.indexOfFirst { bar in it }
                        if (blockIdx >= 0) {
                            selectedBlock = if (selectedBlock == (track.number to blockIdx)) {
                                null
                            } else {
                                track.number to blockIdx
                            }
                        } else {
                            onAddBlock(track.number, bar)
                        }
                    }
                )
            }
        }

        // Barra inferior de transporte del Timeline + Agregar instrumento + Exportar MP3
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onTogglePlayStop,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = if (isPlayingTimeline) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlayingTimeline) "Detener canción" else "Reproducir canción"
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = if (isPlayingTimeline) "Stop" else "Play")
            }

            OutlinedButton(
                onClick = onAddInstrumentClick,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Pista")
            }

            Button(
                onClick = onExportMp3Click,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "MP3")
            }
        }
    }

    if (showRenameDialog) {
        RenameProjectDialog(
            currentName = projectName,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                onRenameProject(newName)
                showRenameDialog = false
            }
        )
    }

    if (showProjectsDialog) {
        ProjectsManagerDialog(
            currentProjectId = projectId,
            projects = recentProjects,
            onDismiss = { showProjectsDialog = false },
            onCreateNew = { newName ->
                onCreateProject(newName)
                showProjectsDialog = false
            },
            onOpenProject = { id ->
                onOpenProject(id)
                showProjectsDialog = false
            },
            onDeleteProject = onDeleteProject
        )
    }
}

@Composable
private fun SelectedBlockActionBar(
    trackName: String,
    blockRange: IntRange,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEditLoop: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$trackName · C${blockRange.first + 1}-C${blockRange.last + 1}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMoveLeft, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Mover izquierda",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onMoveRight, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Mover derecha",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Duplicar bloque",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onEditLoop, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Editar loop",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar bloque",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineTrackRow(
    track: TimelineTrack,
    isAudible: Boolean,
    currentBar: Int,
    selectedBlockIndex: Int?,
    horizontalScrollState: ScrollState,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onTrackTitleClick: () -> Unit,
    onBarCellClick: (Int) -> Unit
) {
    val blockColor = if (track.instrument.usesCoralAccent) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isAudible) 1f else 0.45f),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(124.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onTrackTitleClick)
                ) {
                    Text(
                        text = "${track.number}. ${track.instrument.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.roleLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrackToggleChip(
                        label = "M",
                        active = track.isMuted,
                        activeColor = MaterialTheme.colorScheme.secondary,
                        onClick = onToggleMute
                    )
                    TrackToggleChip(
                        label = "S",
                        active = track.isSolo,
                        activeColor = MaterialTheme.colorScheme.primary,
                        onClick = onToggleSolo
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizontalScrollState),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (bar in 0 until TIMELINE_BARS) {
                    val blockIdx = track.blocks.indexOfFirst { bar in it }
                    val hasBlock = blockIdx >= 0
                    val isSelected = selectedBlockIndex != null && blockIdx == selectedBlockIndex
                    val isPlayhead = bar == currentBar

                    Box(
                        modifier = Modifier
                            .size(width = BarWidth, height = 46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    hasBlock -> blockColor.copy(alpha = if (isSelected) 1f else 0.85f)
                                    isPlayhead -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            )
                            .border(
                                width = if (isSelected || isPlayhead) 2.dp else 0.dp,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onSurface
                                    isPlayhead -> MaterialTheme.colorScheme.secondary
                                    else -> Color.Transparent
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onBarCellClick(bar) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackToggleChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) activeColor else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (active) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun RenameProjectDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Nombre del beat") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("Título") }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun ProjectsManagerDialog(
    currentProjectId: Long,
    projects: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onCreateNew: (String) -> Unit,
    onOpenProject: (Long) -> Unit,
    onDeleteProject: (Long) -> Unit
) {
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Tus proyectos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        placeholder = { Text("Nuevo beat...") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onCreateNew(newName.ifBlank { "Beat ${projects.size + 1}" })
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Crear")
                    }
                }

                LazyColumn(
                    modifier = Modifier.height(210.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(projects, key = { it.id }) { project ->
                        val isCurrent = project.id == currentProjectId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenProject(project.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${project.bpm} BPM",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (projects.size > 1) {
                                    IconButton(
                                        onClick = { onDeleteProject(project.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar proyecto",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
