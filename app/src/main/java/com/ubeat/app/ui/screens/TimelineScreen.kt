package com.ubeat.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ubeat.app.model.TimelineTrackPreview
import com.ubeat.app.model.defaultTimelineTracks

private const val BarCount = 8
private val BarWidth = 48.dp

@Composable
fun TimelineScreen(
    onAddInstrumentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tracks = remember {
        mutableStateListOf<TimelineTrackPreview>().apply {
            addAll(defaultTimelineTracks())
        }
    }
    val hasAnySolo = tracks.any { it.isSolo }
    val timelineScroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Timeline",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Paso 3 de 3 · Ordena tus pistas y loops",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "Vista previa · Fase 4",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Regla superior de compases
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pistas",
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
                for (bar in 1..BarCount) {
                    Box(
                        modifier = Modifier.width(BarWidth),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "C$bar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            itemsIndexed(
                items = tracks,
                key = { _, item -> item.number }
            ) { index, track ->
                val isAudible = !track.isMuted && (!hasAnySolo || track.isSolo)
                TimelineTrackRow(
                    track = track,
                    isAudible = isAudible,
                    horizontalScrollState = timelineScroll,
                    onToggleMute = {
                        tracks[index] = track.copy(isMuted = !track.isMuted)
                    },
                    onToggleSolo = {
                        tracks[index] = track.copy(isSolo = !track.isSolo)
                    }
                )
            }
        }

        Button(
            onClick = onAddInstrumentClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Agregar instrumento")
        }
    }
}

@Composable
private fun TimelineTrackRow(
    track: TimelineTrackPreview,
    isAudible: Boolean,
    horizontalScrollState: androidx.compose.foundation.ScrollState,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit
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
            // Cabecera fija de pista + Mute / Solo
            Column(
                modifier = Modifier.width(124.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column {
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

            // Carril de bloques de loop
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizontalScrollState),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (bar in 0 until BarCount) {
                    val hasBlock = track.blocks.any { bar in it }
                    Box(
                        modifier = Modifier
                            .size(width = BarWidth, height = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (hasBlock) {
                                    blockColor.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            )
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
    activeColor: androidx.compose.ui.graphics.Color,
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
