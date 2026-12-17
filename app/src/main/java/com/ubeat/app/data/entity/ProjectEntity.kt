package com.ubeat.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val bpm: Int = 120,
    val selectedScaleName: String = "C_MAJOR",
    val updatedAtMillis: Long = System.currentTimeMillis()
)
