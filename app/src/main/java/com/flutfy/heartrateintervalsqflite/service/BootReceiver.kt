package com.flutfy.heartrateintervalsqflite.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.flutfy.heartrateintervalsqflite.data.MonitoringPreference

class BootReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if(intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = MonitoringPreference(context)
            if(prefs.isMonitoring) {
                Log.d("BootReceiver", "Restarting monitoring after boot")

                //start service
                val serviceIntent = Intent(context, HeartRateIntervalService::class.java).apply {
                    action = HeartRateIntervalService.ACTION_START
                }
                ContextCompat.startForegroundService(context, serviceIntent)

                val measureIntent = Intent(context, HeartRateIntervalService::class.java).apply {
                    action = HeartRateIntervalService.ACTION_MEASURE
                }
                ContextCompat.startForegroundService(context, measureIntent)
            }
        }
    }
}