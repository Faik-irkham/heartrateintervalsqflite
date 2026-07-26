/* While this template provides a good starting point for using Wear Compose, you can always
 * take a look at https://github.com/android/wear-os-samples/tree/main/ComposeStarter to find the
 * most up to date changes to the libraries and their usages.
 */

package com.flutfy.heartrateintervalsqflite.presentation

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.*
import com.flutfy.heartrateintervalsqflite.R
import com.flutfy.heartrateintervalsqflite.data.AppDatabase
import com.flutfy.heartrateintervalsqflite.data.HeartRateRecord
import com.flutfy.heartrateintervalsqflite.data.MonitoringPreference
import com.flutfy.heartrateintervalsqflite.presentation.theme.HeartRateIntervalSqfliteTheme
import com.flutfy.heartrateintervalsqflite.service.HeartRateAlarmReceiver
import com.flutfy.heartrateintervalsqflite.service.HeartRateIntervalService
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HeartRateIntervalSqliteApp()
        }
    }
}

@Composable
fun HeartRateIntervalSqliteApp() {
    HeartRateIntervalSqfliteTheme {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val prefs = remember { MonitoringPreference(context) }
        val database = remember { AppDatabase.getDatabase(context) }
        val history by database.heartRateDao().getAll().collectAsState(initial = emptyList())

        var heartRate by remember { mutableFloatStateOf(prefs.lastHeartRate) }
        var isMonitoring by remember { mutableStateOf(prefs.isMonitoring) }
        var isMeasuring by remember { mutableStateOf(false) }
        var selectedInterval by remember { mutableStateOf(prefs.selectedInterval) }
        var lastReadingTime by remember { mutableStateOf(prefs.lastReadingTime) }

        val mainPermissions = remember {
            val list = mutableListOf(Manifest.permission.BODY_SENSORS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                list.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            list
        }

        var permissionsGranted by remember {
            mutableStateOf(
                mainPermissions.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
            )
        }

        var backgroundPermissionGranted by remember {
            mutableStateOf(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.BODY_SENSORS_BACKGROUND
                    ) == PackageManager.PERMISSION_GRANTED
                } else true
            )
        }

        var canScheduleExactAlarms by remember {
            mutableStateOf(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    alarmManager.canScheduleExactAlarms()
                } else true
            )
        }

        fun checkAllPermissions() {
            permissionsGranted = mainPermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
            backgroundPermissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.BODY_SENSORS_BACKGROUND
                ) == PackageManager.PERMISSION_GRANTED
            } else true
            
            canScheduleExactAlarms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarmManager.canScheduleExactAlarms()
            } else true
        }

        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->
            permissionsGranted = mainPermissions.all { result[it] == true }
        }

        val backgroundLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            backgroundPermissionGranted = isGranted
        }

        // Re-check permissions when coming back to app
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    checkAllPermissions()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        LaunchedEffect(Unit) {
            if (!permissionsGranted) {
                launcher.launch(mainPermissions.toTypedArray())
            }
        }

        // Check background permission when foreground is granted
        LaunchedEffect(permissionsGranted) {
            if (permissionsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                backgroundPermissionGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.BODY_SENSORS_BACKGROUND
                ) == PackageManager.PERMISSION_GRANTED
            }
        }

        // Receiver for HR updates from service
        DisposableEffect(Unit) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    when (intent?.action) {
                        HeartRateIntervalService.ACTION_HR_MEASURING -> {
                            isMeasuring = true
                        }

                        HeartRateIntervalService.ACTION_HR_UPDATE -> {
                            val rate =
                                intent.getFloatExtra(HeartRateIntervalService.EXTRA_HR_VALUE, 0f)
                            isMeasuring = false
                            if (rate > 0) {
                                heartRate = rate
                                lastReadingTime =
                                    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                            }
                        }
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(HeartRateIntervalService.ACTION_HR_UPDATE)
                addAction(HeartRateIntervalService.ACTION_HR_MEASURING)
            }
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            onDispose {
                context.unregisterReceiver(receiver)
            }
        }
        AppScaffold {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (!permissionsGranted) {
                    PermissionDeniedScreen(
                        message = "Sensors & Notification required",
                        onRequestPermission = {
                            launcher.launch(mainPermissions.toTypedArray())
                        },
                        onOpenSettings = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    )
                } else if (!backgroundPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    BackgroundPermissionScreen(
                        onGrantClicked = {
                            backgroundLauncher.launch(Manifest.permission.BODY_SENSORS_BACKGROUND)
                        },
                        onOpenSettings = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }
                    )
                } else if (!canScheduleExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ExactAlarmPermissionScreen {
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }
                } else {
                    MainScreen(
                        heartRate = heartRate,
                        isMonitoring = isMonitoring,
                        isMeasuring = isMeasuring,
                        selectedInterval = selectedInterval,
                        lastReadingTime = lastReadingTime,
                        history = history,
                        onIntervalChange = {
                            selectedInterval = it
                            prefs.selectedInterval = it
                        },
                        onToggleMonitoring = {
                            if (isMonitoring) {
                                stopMonitoring(context, prefs)
                                isMonitoring = false
                                isMeasuring = false
                            } else {
                                startMonitoring(context, selectedInterval, prefs)
                                isMonitoring = true
                                isMeasuring = true
                            }
                        }
                    )
                }
            }
        }
    }
}


@Composable
fun MainScreen(
    heartRate: Float,
    isMonitoring: Boolean,
    isMeasuring: Boolean,
    selectedInterval: Int,
    lastReadingTime: String,
    history: List<HeartRateRecord>,
    onIntervalChange: (Int) -> Unit,
    onToggleMonitoring: () -> Unit
) {
    val listState = rememberTransformingLazyColumnState()
    val context = LocalContext.current

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            state = listState
        ) {
            item {
                Text(
                    text = stringResource(R.string.heart_rate_label),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                Text(
                    text = if (isMeasuring) "..." else if (heartRate > 0) "${heartRate.toInt()}" else "--",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            item {
                Text(
                    text = stringResource(R.string.bpm_unit),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            if (lastReadingTime.isNotEmpty()) {
                item {
                    Text(
                        text = "Last: $lastReadingTime",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IntervalButton(3, selectedInterval == 3) { onIntervalChange(3) }
                    IntervalButton(5, selectedInterval == 5) { onIntervalChange(5) }
                    IntervalButton(10, selectedInterval == 10) { onIntervalChange(10) }
                }
            }

            item {
                Button(
                    onClick = onToggleMonitoring,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = if (isMonitoring) ButtonDefaults.buttonColors(containerColor = Color.Red) else ButtonDefaults.buttonColors()
                ) {
                    Text(text = if (isMonitoring) stringResource(R.string.stop_monitoring) else stringResource(R.string.start_monitoring))
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
                }
                items(history.take(10)) { record ->
                    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(record.timestamp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = time, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${record.heartRate.toInt()} BPM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
                    TextButton(onClick = {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                    }) {
                        Text("Optimize Battery", style = MaterialTheme.typography.labelSmall, color = Color.Yellow)
                    }
                }
            }
        }
    }
}

@Composable
fun IntervalButton(minutes: Int, isSelected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
        colors = if (isSelected) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors()
    ) {
        Text(text = "$minutes", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun PermissionDeniedScreen(message: String, onRequestPermission: () -> Unit, onOpenSettings: () -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            state = listState
        ) {
            item {
                Text(
                    text = "Permission Required",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            item {
                Text(
                    text = message,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            item {
                Button(onClick = onRequestPermission, modifier = Modifier.fillMaxWidth()) {
                    Text("1. Grant Permissions")
                }
            }
            item {
                Text(
                    text = "If dialog doesn't appear:",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                FilledTonalButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("2. Open Settings")
                }
            }
        }
    }
}

@Composable
fun ExactAlarmPermissionScreen(onOpenSettings: () -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            state = listState
        ) {
            item {
                Text(
                    text = "Alarms & Reminders",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            item {
                Text(
                    text = "To schedule heart rate measurements accurately, please enable 'Alarms & Reminders' for this app.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            item {
                Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("Open Alarm Settings")
                }
            }
        }
    }
}

@Composable
fun BackgroundPermissionScreen(onGrantClicked: () -> Unit, onOpenSettings: () -> Unit) {
    val listState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            state = listState
        ) {
            item {
                Text(
                    text = "Background Access Required",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            item {
                Text(
                    text = "To monitor heart rate while the screen is off, you must set Sensor permission to 'Allow all the time'.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            item {
                Button(onClick = onGrantClicked, modifier = Modifier.fillMaxWidth()) {
                    Text("1. Request Permission")
                }
            }
            item {
                Text(
                    text = "After requesting, if not granted, go to settings:",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                FilledTonalButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("2. Open Settings")
                }
            }
        }
    }
}

private fun startMonitoring(context: Context, intervalMinutes: Int, prefs: MonitoringPreference) {
    prefs.isMonitoring = true
    prefs.selectedInterval = intervalMinutes

    val serviceIntent = Intent(context, HeartRateIntervalService::class.java).apply {
        action = HeartRateIntervalService.ACTION_START
        putExtra(HeartRateIntervalService.EXTRA_INTERVAL_MINUTES, intervalMinutes)
    }
    ContextCompat.startForegroundService(context, serviceIntent)

    scheduleFirstAlarm(context, intervalMinutes)

    val measureIntent = Intent(context, HeartRateIntervalService::class.java).apply {
        action = HeartRateIntervalService.ACTION_MEASURE
    }
    ContextCompat.startForegroundService(context, measureIntent)
}

private fun scheduleFirstAlarm(context: Context, intervalMinutes: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, HeartRateAlarmReceiver::class.java).apply {
        putExtra(HeartRateIntervalService.EXTRA_INTERVAL_MINUTES, intervalMinutes)
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context, 0, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val intervalMillis = intervalMinutes * 60 * 1000L
    val triggerAt = System.currentTimeMillis() + intervalMillis

    Log.d("MainActivity", "Scheduling first EXACT alarm in $intervalMinutes mins")

    val alarmInfo = AlarmManager.AlarmClockInfo(triggerAt, pendingIntent)
    alarmManager.setAlarmClock(alarmInfo, pendingIntent)
}

private fun stopMonitoring(context: Context, prefs: MonitoringPreference) {
    prefs.isMonitoring = false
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