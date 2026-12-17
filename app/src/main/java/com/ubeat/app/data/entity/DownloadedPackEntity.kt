package com.ubeat.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloaded_packs")
data class DownloadedPackEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val categoryId: String,
    val version: String,
    val sha256: String,
    val localPath: String,
    val sizeBytes: Long,
    val downloadedAtMillis: Long = System.currentTimeMillis()
)
