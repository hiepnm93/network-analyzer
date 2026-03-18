package com.networkanalyzer.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeedTestDao {
    @Query("SELECT * FROM speed_tests ORDER BY timestamp DESC")
    fun getAll(): Flow<List<SpeedTestEntity>>

    @Insert
    suspend fun insert(entity: SpeedTestEntity)

    @Query("DELETE FROM speed_tests")
    suspend fun deleteAll()
}
