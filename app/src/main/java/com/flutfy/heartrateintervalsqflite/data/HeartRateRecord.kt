package com.flutfy.heartrateintervalsqflite.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "heart_rate_records")
data class HeartRateRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val heartRate: Float,
    val timestamp: Long = System.currentTimeMillis()
)
