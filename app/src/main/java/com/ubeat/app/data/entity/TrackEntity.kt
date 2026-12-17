package com.ubeat.app.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tracks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["projectId"])]
)
data class TrackEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val projectId: Long,
    val trackNumber: Int,
    val instrumentId: String,
    val roleLabel: String,
    val editorModeName: String,
    val stepCount: Int,
    val volume: Float,
    val isMuted: Boolean,
    val isSolo: Boolean,
    val activeStepsData: String,
    val pianoNotesData: String,
    val blocksData: String,
    val vocalFilePath: String? = null,
    val vocalPreset: String = "NONE"
)
