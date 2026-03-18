package com.networkanalyzer.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [SpeedTestEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun speedTestDao(): SpeedTestDao
}
