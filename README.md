# Wear OS Heart Rate Interval Monitor (Room/SQLite)

Aplikasi Wear OS untuk memantau detak jantung secara berkala (interval) dan menyimpannya ke dalam database lokal menggunakan **Room (SQLite)**. Aplikasi ini dirancang untuk tetap berjalan di latar belakang bahkan saat layar mati.

## Fitur Utama
- **Pemantauan Berkala**: Pilihan interval 3, 5, atau 10 menit.
- **Background Tracking**: Tetap mengukur detak jantung saat layar mati menggunakan `AlarmClock` yang presisi.
- **Penyimpanan Lokal**: Menyimpan riwayat detak jantung ke database SQLite (Room).
- **Auto-Restart**: Monitoring otomatis berjalan kembali setelah perangkat di-reboot.
- **Battery Friendly**: Menggunakan sensor hanya saat diperlukan (on-demand).

---

## 🛠 Panduan Pembuatan (Tutorial)

### Langkah 1: Konfigurasi Build (Gradle)
Tambahkan dependensi untuk **Room** dan **KSP** di `build.gradle.kts` (app) untuk mendukung database:

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp) // Untuk pemrosesan database
}

dependencies {
    // Wear OS & Compose
    implementation(libs.compose.material3)
    
    // Room Database
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
}
```

### Langkah 2: Membuat Database (Data Layer)
1. **Entity**: Definisikan tabel untuk menyimpan data.
2. **DAO**: Buat antarmuka untuk operasi SQL (Insert/Select).
3. **Database**: Class utama Room sebagai entry point.

### Langkah 3: Background Service & Alarm
Aplikasi ini menggunakan **Foreground Service** untuk berinteraksi dengan sensor dan **AlarmManager** untuk menjadwalkan pengukuran berikutnya.

- **HeartRateIntervalService**: Menangani sensor detak jantung dan menyimpan hasil ke database.
- **HeartRateAlarmReceiver**: Membangunkan sistem setiap X menit untuk memulai pengukuran baru.

### Langkah 4: Pengaturan Izin (Permissions)
Wear OS memerlukan izin khusus untuk sensor latar belakang. Tambahkan ini di `AndroidManifest.xml`:
- `BODY_SENSORS`
- `BODY_SENSORS_BACKGROUND` (Penting untuk Wear OS 4+)
- `FOREGROUND_SERVICE_HEALTH`
- `WAKE_LOCK`

---

## 📱 Cara Menggunakan
1. **Grant Permissions**: Saat pertama kali dibuka, berikan izin Sensor dan Notifikasi.
2. **Background Access**: Masuk ke pengaturan jam tangan dan ubah izin Sensor menjadi **"Allow all the time"**.
3. **Pilih Interval**: Pilih antara 3, 5, atau 10 menit.
4. **Start**: Tekan tombol "Start Monitoring". Aplikasi akan mulai mengukur dan menyimpan data secara otomatis.

---

## 🏗 Struktur Proyek
```text
com.flutfy.heartrateintervalsqflite
├── data
│   ├── AppDatabase.kt        # Database Room
│   ├── HeartRateDao.kt       # Query SQL
│   ├── HeartRateRecord.kt    # Tabel Entity
│   └── MonitoringPreference.kt # Simpan status via SharedPrefs
├── service
│   ├── HeartRateIntervalService.kt # Logika pengukuran sensor
│   ├── HeartRateAlarmReceiver.kt   # Penjadwal interval (Alarm)
│   └── BootReceiver.kt             # Auto-start setelah reboot
└── presentation
    ├── MainActivity.kt       # UI Utama (Compose)
    └── theme                 # Tema Material3 Wear OS
```

## Catatan Teknis
- Menggunakan `AlarmManager.setAlarmClock` untuk akurasi terbaik dan kepatuhan terhadap kebijakan "Doze Mode" di Android.
- `WakeLock` digunakan selama 30 detik saat pengukuran untuk menjamin sensor mendapatkan nilai sebelum sistem kembali tidur.
