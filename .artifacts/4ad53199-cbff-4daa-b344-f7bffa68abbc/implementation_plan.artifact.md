# Implementasi SQLite (Room) untuk Riwayat Detak Jantung

Rencana ini akan menambahkan database lokal menggunakan **Room Persistence Library** untuk menyimpan setiap pembacaan detak jantung ke dalam database SQLite.

## Perubahan yang Diusulkan

### Konfigurasi Build
- Menambahkan plugin **KSP (Kotlin Symbol Processing)**.
- Menambahkan dependensi **Room** (runtime, ktx, dan compiler).

### [Data Layer](file:///Users/faikirkham/kotlin/heartrateintervalsqflite/app/src/main/java/com/flutfy/heartrateintervalsqflite/data)

#### [NEW] [HeartRateRecord.kt](file:///Users/faikirkham/kotlin/heartrateintervalsqflite/app/src/main/java/com/flutfy/heartrateintervalsqflite/data/HeartRateRecord.kt)
Entity class untuk tabel database.
- `id`: Primary key (auto-generate).
- `heartRate`: Nilai BPM (Float).
- `timestamp`: Waktu perekaman (Long).

#### [NEW] [HeartRateDao.kt](file:///Users/faikirkham/kotlin/heartrateintervalsqflite/app/src/main/java/com/flutfy/heartrateintervalsqflite/data/HeartRateDao.kt)
Interface untuk akses data.
- `insert(record)`: Menyimpan data baru.
- `getAll()`: Mengambil semua data (diurutkan berdasarkan waktu terbaru).
- `deleteAll()`: Menghapus riwayat (opsional).

#### [NEW] [AppDatabase.kt](file:///Users/faikirkham/kotlin/heartrateintervalsqflite/app/src/main/java/com/flutfy/heartrateintervalsqflite/data/AppDatabase.kt)
Class utama Room database.

### [Service Layer](file:///Users/faikirkham/kotlin/heartrateintervalsqflite/app/src/main/java/com/flutfy/heartrateintervalsqflite/service)

#### [MODIFY] [HeartRateIntervalService.kt](file:///Users/faikirkham/kotlin/heartrateintervalsqflite/app/src/main/java/com/flutfy/heartrateintervalsqflite/service/HeartRateIntervalService.kt)
- Inisialisasi database.
- Saat `onSensorChanged` menerima detak jantung yang valid (> 0), data akan disimpan ke database menggunakan Coroutine.

## Rencana Verifikasi

### Tes Otomatis
- Menjalankan build Gradle untuk memastikan dependensi terpasang dengan benar.

### Verifikasi Manual
- Menjalankan aplikasi, memulai monitoring, dan memverifikasi melalui logcat bahwa data berhasil disimpan ke database.
- (Opsional/Masa Depan) Menambahkan layar "History" untuk menampilkan data yang tersimpan.

## Pertanyaan Terbuka
- Apakah Anda ingin data lama otomatis dihapus setelah periode tertentu (misal: simpan hanya 7 hari terakhir)?
