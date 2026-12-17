package com.ubeat.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.ubeat.app.data.dao.UbeatDao
import com.ubeat.app.data.entity.DownloadedPackEntity
import com.ubeat.app.data.entity.ProjectEntity
import com.ubeat.app.data.entity.TrackEntity

@Database(
    entities = [
        ProjectEntity::class,
        TrackEntity::class,
        DownloadedPackEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class UbeatDatabase : RoomDatabase() {

    abstract fun ubeatDao(): UbeatDao

    companion object {
        @Volatile
        private var INSTANCE: UbeatDatabase? = null

        fun getInstance(context: Context): UbeatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UbeatDatabase::class.java,
                    "ubeat.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
