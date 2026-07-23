package com.flutfy.heartrateintervalsqflite.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import android.util.Log
import android.content.pm.ServiceInfo
import com.flutfy.heartrateintervalsqflite.data.AppDatabase
import com.flutfy.heartrateintervalsqflite.data.HeartRateRecord
import com.flutfy.heartrateintervalsqflite.data.MonitoringPreference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HeartRateIntervalService : Service(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var hearRateSensor: Sensor? = null
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var prefs: MonitoringPreference
    private lateinit var database: AppDatabase
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val timeoutRunnable = Runnable {
        Log.d(TAG, "Measurement timeout reached")
        stopMeasurement()
        broadcastUpdate(0f)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification("Timeout: No HR detected"))
    }

    companion object {
        private const val TAG = "HeartRateIntervalService"
        private const val CHANNEL_ID = "HearRateChannel"
        private const val NOTIFICATION_ID = 1

        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_MEASURE = "ACTION_MEASURE"
        const val EXTRA_INTERVAL_MINUTES = "EXTRA_INTERVAL_MINUTES"

        const val ACTION_HR_UPDATE = "com.flutfy.heartrateintervalsqflite.ACTION_HR_UPDATE"
        const val ACTION_HR_MEASURING = "com.flutfy.heartrateintervalsqflite.ACTION_HR_MEASURING"
        const val EXTRA_HR_VALUE = "EXTRA_HR_VALUE"
    }

    override fun onCreate() {
        super.onCreate()
        prefs = MonitoringPreference(this)
        database = AppDatabase.getDatabase(this)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        hearRateSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        Log.d(TAG, "onStartCommand: $action")
        when (action) {
            ACTION_START -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, createNotification("Monitoring started"), ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
                } else {
                    startForeground(NOTIFICATION_ID, createNotification("Monitoring started"))
                }
            }
            ACTION_MEASURE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, createNotification("Measuring heart rate..."), ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
                } else {
                    startForeground(NOTIFICATION_ID, createNotification("Measuring heart rate..."))
                }
                startMeasurement()
            }
            ACTION_STOP -> {
                stopForeground(true)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startMeasurement() {
        if(hearRateSensor != null) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HeartRateIntervalService::WakeLock")
            wakeLock?.acquire(35000L)

            sensorManager.registerListener(this, hearRateSensor, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d(TAG, "Measurement started")

            sendBroadcast(Intent(ACTION_HR_MEASURING).setPackage(packageName))

            handler.removeCallbacks(timeoutRunnable)
            handler.postDelayed(timeoutRunnable, 30000)
        } else {
            Log.e(TAG, "Heart rate sensor not available")
            stopMeasurement()
        }
    }

    private fun stopMeasurement() {
        handler.removeCallbacks(timeoutRunnable)
        sensorManager.unregisterListener(this)
        if(wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        Log.d(TAG, "Measuremnt Stopped")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_HEART_RATE) {
            val rate = event.values.getOrNull(0) ?: 0f
            if(rate > 0) {
                Log.d(TAG, "Heart rate received: $rate")
                prefs.lastHeartRate = rate
                prefs.lastReadingTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                
                // Save to database
                serviceScope.launch {
                    database.heartRateDao().insert(HeartRateRecord(heartRate = rate))
                }

                broadcastUpdate(rate)
                stopMeasurement()
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify(NOTIFICATION_ID, createNotification("last Reading: ${rate.toInt()} BPM"))
            }
        }
    }

    private fun broadcastUpdate(rate: Float) {
        val intent = Intent(ACTION_HR_UPDATE).apply {
            putExtra(EXTRA_HR_VALUE, rate)
            setPackage(packageName)
        }
        sendBroadcast(intent)
        Log.d(TAG, "Broadcast sent: $rate")
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Heart Rate Monitoring",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(content: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Heart Rate Interval")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setOngoing(true)
            .build()
    }
}