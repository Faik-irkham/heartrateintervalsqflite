package com.flutfy.heartrateintervalsqflite.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

class HeartRateAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val intervalMinutes = intent.getIntExtra(HeartRateIntervalService.EXTRA_INTERVAL_MINUTES, 3)
        Log.d("HRAlaramRECEIVER", "!!! EXACT ALARM TRIGGERED !!! Interval: $intervalMinutes")

        if(intervalMinutes > 0) {
            scheduleNext(context, intervalMinutes)
        }

        val serviceIntent = Intent(context, HeartRateIntervalService::class.java).apply {
            action = HeartRateIntervalService.ACTION_MEASURE
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    private fun scheduleNext(context: Context, intervalMinutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, HeartRateAlarmReceiver::class.java).apply {
            putExtra(HeartRateIntervalService.EXTRA_INTERVAL_MINUTES, intervalMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val intervalMillis = intervalMinutes * 60 * 1000L
        val triggerArt = System.currentTimeMillis() + intervalMillis

        Log.d("HRAlarmReceiver", "Scheduling EXACT alarm clock in $intervalMinutes mins")

        val alarmInfo = AlarmManager.AlarmClockInfo(triggerArt, pendingIntent)
        alarmManager.setAlarmClock(alarmInfo, pendingIntent)
    }
}