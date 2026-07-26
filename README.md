# Wear OS Heart Rate Interval Monitor (Room/SQLite)

Aplikasi Wear OS untuk memantau detak jantung secara berkala (interval) dan menyimpannya ke dalam database lokal menggunakan **Room (SQLite)**. Aplikasi ini dirancang untuk tetap berjalan di latar belakang secara presisi, bahkan saat layar mati atau perangkat dalam mode hemat daya.

## Fitur Utama

- **Pemantauan Berkala**: Pilihan interval 3, 5, atau 10 menit.
- **Background Tracking**: Menggunakan `AlarmClock` yang presisi untuk menjadwalkan pengukuran saat perangkat tidur.
- **Penyimpanan Lokal**: Riwayat detak jantung disimpan secara permanen di database SQLite menggunakan **Room**.
- **Auto-Restart**: Monitoring otomatis berjalan kembali setelah perangkat di-reboot (Boot Receiver).
- **Modern UI**: Dibangun menggunakan **Compose for Wear OS** dengan Material 3.
- **Smart Permission Flow**: Pengecekan izin otomatis (Sensors, Notifications, Background Access, dan Exact Alarms) dengan sinkronisasi langsung saat kembali dari pengaturan.

---

## Persyaratan Sistem & Izin

Aplikasi ini memerlukan beberapa izin khusus agar dapat berfungsi maksimal di versi Android terbaru (Android 13/14+):

1.  **Body Sensors**: Untuk membaca detak jantung saat aplikasi terbuka.
2.  **Notifications**: Untuk menampilkan status monitoring di bilah notifikasi (Foreground Service).
3.  **Background Sensors ("Allow all the time")**: Wajib diberikan agar sensor tetap bisa dibaca saat layar mati atau jam tangan tidak sedang aktif digunakan.
4.  **Alarms & Reminders (Exact Alarms)**: Wajib diaktifkan di pengaturan sistem agar jadwal pengukuran tetap tepat waktu (presisi) dan tidak ditunda oleh sistem penghemat baterai Android.

---

## 📱 Cara Menggunakan

1.  **Grant Permissions**: Saat pertama kali dibuka, berikan izin Sensor dan Notifikasi.
2.  **Enable Background Access**:
    - Aplikasi akan mengarahkan Anda ke pengaturan.
    - Cari bagian Permissions, pilih Sensors, lalu setel ke **"Allow all the time"**.
3.  **Enable Alarms & Reminders**:
    - Klik tombol **"Open Alarm Settings"** yang muncul jika izin ini belum aktif.
    - Cari aplikasi ini dan aktifkan opsi **"Allow setting alarms and reminders"**.
4.  **Start Monitoring**: Setelah semua izin diberikan, aplikasi akan otomatis masuk ke layar utama. Pilih interval dan tekan **"Start"**.

---

## Struktur Proyek

```text
com.flutfy.heartrateintervalsqflite
├── data
│   ├── AppDatabase.kt        # Singleton Database Room
│   ├── HeartRateDao.kt       # Interface Query SQL
│   ├── HeartRateRecord.kt    # Entity/Definisi Tabel
│   └── MonitoringPreference.kt # Penyimpanan status (SharedPrefs)
├── service
│   ├── HeartRateIntervalService.kt # Foreground Service (Logika Sensor)
│   ├── HeartRateAlarmReceiver.kt   # Penjadwal Exact Alarm
│   └── BootReceiver.kt             # Auto-start setelah Reboot
└── presentation
    ├── MainActivity.kt       # UI Utama & Logika Izin (Compose)
    └── theme                 # Wear OS Material3 Theme
```

## Catatan Teknis

- **Foreground Service**: Menggunakan tipe `health` (wajib di Android 14+) untuk memastikan layanan tidak dimatikan paksa.
- **Database Threading**: Menggunakan Kotlin Coroutines untuk memastikan penulisan ke database tidak mengganggu responsivitas UI.
- **WakeLock**: CPU dijaga tetap aktif selama maksimal 30 detik saat proses pembacaan sensor detak jantung berlangsung di latar belakang.
- **Target SDK**: Dioptimalkan untuk **Android 15 (API 35)**.
