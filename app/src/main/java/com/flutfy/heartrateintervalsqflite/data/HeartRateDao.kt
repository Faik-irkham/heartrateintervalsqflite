package com.flutfy.heartrateintervalsqflite.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HeartRateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: HeartRateRecord)

    @Query("SELECT * FROM heart_rate_records ORDER BY timestamp DESC")
    fun getAll(): Flow<List<HeartRateRecord>>

    @Query("DELETE FROM heart_rate_records")
    suspend fun deleteAll()
}
