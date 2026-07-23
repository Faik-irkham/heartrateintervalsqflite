package com.flutfy.heartrateintervalsqflite.data

import android.content.Context
import android.content.SharedPreferences

class MonitoringPreference(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("monitoring_prefs", Context.MODE_PRIVATE)

    var isMonitoring: Boolean
        get() = prefs.getBoolean("is_monitoring", false)
        set(value) = prefs.edit().putBoolean("is_monitoring", value).apply()

    var selectedInterval: Int
        get() = prefs.getInt("Selected_interval", 3)
        set(value) = prefs.edit().putInt("Selected_interval", value).apply()

    var lastHeartRate: Float
        get() = prefs.getFloat("last_heart_rate", 0f)
        set(value) = prefs.edit().putFloat("last_heart_rate", value).apply()

    var lastReadingTime: String
        get() = prefs.getString("last_reading_time", "") ?: ""
        set(value) = prefs.edit().putString("last_reading_time", value).apply()
}