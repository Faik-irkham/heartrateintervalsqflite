package com.flutfy.heartrateintervalsqflite.presentation

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.flutfy.heartrateintervalsqflite.data.AppDatabase
import com.flutfy.heartrateintervalsqflite.data.HeartRateRecord
import com.flutfy.heartrateintervalsqflite.data.MonitoringPreference
import com.flutfy.heartrateintervalsqflite.service.HeartRateAlarmReceiver
import com.flutfy.heartrateintervalsqflite.service.HeartRateIntervalService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.*

class HeartRateViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val prefs = MonitoringPreference(context)
    private val database = AppDatabase.getDatabase(context)

    val history: StateFlow<List<HeartRateRecord>> = database.heartRateDao().getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _heartRate = MutableStateFlow(prefs.lastHeartRate)
    val heartRate = _heartRate.asStateFlow()

    private val _isMonitoring = MutableStateFlow(prefs.isMonitoring)
    val isMonitoring = _isMonitoring.asStateFlow()

    private val _isMeasuring = MutableStateFlow(false)
    val isMeasuring = _isMeasuring.asStateFlow()

    private val _selectedInterval = MutableStateFlow(prefs.selectedInterval)
    val selectedInterval = _selectedInterval.asStateFlow()

    private val _lastReadingTime = MutableStateFlow(prefs.lastReadingTime)
    val lastReadingTime = _lastReadingTime.asStateFlow()

    fun updateHeartRate(rate: Float) {
        if (rate > 0) {
            _heartRate.value = rate
            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            _lastReadingTime.value = time
            _isMeasuring.value = false
        }
    }

    fun setMeasuring(isMeasuring: Boolean) {
        _isMeasuring.value = isMeasuring
    }

    fun setInterval(minutes: Int) {
        _selectedInterval.value = minutes
        prefs.selectedInterval = minutes
    }

    fun toggleMonitoring() {
        if (_isMonitoring.value) {
            stopMonitoring()
        } else {
            startMonitoring()
        }
    }

    private fun startMonitoring() {
        _isMonitoring.value = true
        prefs.isMonitoring = true
        _isMeasuring.value = true

        val serviceIntent = Intent(context, HeartRateIntervalService::class.java).apply {
            action = HeartRateIntervalService.ACTION_START
            putExtra(HeartRateIntervalService.EXTRA_INTERVAL_MINUTES, _selectedInterval.value)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        scheduleAlarm(_selectedInterval.value)

        val measureIntent = Intent(context, HeartRateIntervalService::class.java).apply {
            action = HeartRateIntervalService.ACTION_MEASURE
        }
        ContextCompat.startForegroundService(context, measureIntent)
    }

    private fun stopMonitoring() {
        _isMonitoring.value = false
        prefs.isMonitoring = false
        _isMeasuring.value = false

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HeartRateAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        val serviceIntent = Intent(context, HeartRateIntervalService::class.java).apply {
            action = HeartRateIntervalService.ACTION_STOP
        }
        context.startService(serviceIntent)
    }

    private fun scheduleAlarm(intervalMinutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HeartRateAlarmReceiver::class.java).apply {
            putExtra(HeartRateIntervalService.EXTRA_INTERVAL_MINUTES, intervalMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAt = System.currentTimeMillis() + (intervalMinutes * 60 * 1000L)
        val alarmInfo = AlarmManager.AlarmClockInfo(triggerAt, pendingIntent)
        alarmManager.setAlarmClock(alarmInfo, pendingIntent)
    }
}
