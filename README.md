# Wear OS Heart Rate Interval Monitor (Room/SQLite)

Aplikasi Wear OS untuk memantau detak jantung secara berkala (interval) dan menyimpannya ke dalam database lokal menggunakan **Room (SQLite)**. Aplikasi ini dirancang untuk tetap berjalan di latar belakang bahkan saat layar mati.

## Fitur Utama

- **Pemantauan Berkala**: Pilihan interval 3, 5, atau 10 menit.
- **Background Tracking**: Tetap mengukur detak jantung saat layar mati menggunakan `AlarmClock` yang presisi.
- **Penyimpanan Lokal**: Menyimpan riwayat detak jantung ke database SQLite (Room).
- **Auto-Restart**: Monitoring otomatis berjalan kembali setelah perangkat di-reboot.
- **Battery Friendly**: Menggunakan sensor hanya saat diperlukan (on-demand) dengan optimasi `WakeLock`.

---

## Panduan Pembuatan

### Langkah 1: Konfigurasi Build (Gradle)

Tambahkan dependensi untuk **Room** dan **KSP** di `app/build.gradle.kts`:

```kotlin
plugins {
    alias(libs.plugins.ksp) // Tambahkan plugin KSP
}

dependencies {
    // Room Database
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
}
```

### Langkah 2: Membuat Data Layer (Room)

1. **Entity (`HeartRateRecord.kt`)**:
   ```kotlin
   @Entity(tableName = "heart_rate_records")
   data class HeartRateRecord(
       @PrimaryKey(autoGenerate = true) val id: Long = 0,
       val heartRate: Float,
       val timestamp: Long = System.currentTimeMillis()
   )
   ```

2. **DAO (`HeartRateDao.kt`)**:
   ```kotlin
   @Dao
   interface HeartRateDao {
       @Insert(onConflict = OnConflictStrategy.REPLACE)
       suspend fun insert(record: HeartRateRecord)

       @Query("SELECT * FROM heart_rate_records ORDER BY timestamp DESC")
       fun getAll(): Flow<List<HeartRateRecord>>
   }
   ```

3. **Database (`AppDatabase.kt`)**: Singleton untuk akses database.

### Langkah 3: Background Service & Alarm

Aplikasi menggunakan kombinasi **Foreground Service** dan **AlarmManager**:

- **HeartRateIntervalService**: Menangani pendaftaran sensor dan penyimpanan data ke Room.
- **HeartRateAlarmReceiver**: Dipicu oleh `AlarmManager` untuk menjalankan service setiap interval yang dipilih.

### Langkah 4: Pengaturan Izin (Permissions)

Penting untuk mendeklarasikan izin ini di `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.BODY_SENSORS" />
<uses-permission android:name="android.permission.BODY_SENSORS_BACKGROUND" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_HEALTH" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
```

---

## 📱 Cara Menggunakan

1. **Grant Permissions**: Saat pertama kali dibuka, berikan izin Sensor dan Notifikasi.
2. **Background Access**: 
   - Masuk ke **Settings > Apps > Permissions** di jam tangan.
   - Pilih aplikasi ini, lalu setel Sensors ke **"Allow all the time"**.
3. **Battery Optimization**: Klik tombol **"Optimize Battery"** di dalam aplikasi dan pilih "Allow" agar Android tidak mematikan service latar belakang.
4. **Start**: Pilih interval (3/5/10 menit) lalu tekan tombol **"Start Monitoring"**.

---

## 🏗 Struktur Proyek

```text
com.flutfy.heartrateintervalsqflite
├── data
│   ├── AppDatabase.kt        # Singleton Database
│   ├── HeartRateDao.kt       # Interface Query
│   ├── HeartRateRecord.kt    # Definisi Tabel
│   └── MonitoringPreference.kt # Status Monitoring
├── service
│   ├── HeartRateIntervalService.kt # Logika Sensor & Database Insert
│   ├── HeartRateAlarmReceiver.kt   # Penjadwal Pengulangan
│   └── BootReceiver.kt             # Auto-start setelah Reboot
└── presentation
    ├── MainActivity.kt       # UI Utama (Compose Wear OS)
    └── theme                 # Wear OS Material3 Theme
```

## Catatan Teknis

- **Presisi**: Menggunakan `AlarmManager.setAlarmClock` untuk menembus Doze Mode.
- **Keamanan Data**: Menggunakan Coroutines (`serviceScope`) untuk operasi database agar UI tetap responsif.
- **Wakelock**: Memastikan CPU tetap terjaga selama 30 detik saat proses sinkronisasi sensor detak jantung.
