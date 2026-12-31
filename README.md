# WatchNavi Bridge — Navigasi untuk Redmi Watch 5 Active

Aplikasi Android pendamping untuk menampilkan arahan *turn-by-turn* dari **Google Maps** ke layar **Redmi Watch 5 Active** (2.0" 320×385px) melalui **Mi Fitness**.

## Catatan Hardware Redmi Watch 5 Active
Redmi Watch 5 Active menggunakan firmware RTOS/Vela terkunci tanpa App Store dan tidak mendukung instalasi aplikasi native (`.rpk`) secara resmi. Oleh karena itu, aplikasi ini bekerja dengan memformat ulang notifikasi Google Maps menjadi HUD navigasi yang ringkas (panah arah, jarak, nama jalan, ETA) serta menyaring getaran (*milestone* `1km`, `500m`, `300m`, `150m`, `50m`, `20m`) agar nyaman saat berkendara.

## Cara Build menjadi APK (untuk diinstal di HP)
1. **Via Android Studio (Lokal):**
   - Buka folder `WatchNaviBridge` di Android Studio.
   - Tunggu Gradle sync selesai, lalu klik **Build → Build Bundle(s) / APK(s) → Build APK(s)** atau langsung **Run** ke HP Anda.
2. **Via GitHub Actions (Tanpa perlu install Android Studio):**
   - Upload folder `WatchNaviBridge` ke repositori GitHub Anda.
   - Buka tab **Actions → Build WatchNavi Bridge APK → Run workflow**.
   - Unduh file `WatchNaviBridge-debug-apk` (`app-debug.apk`) lalu instal di HP Android Anda.

## Cara Penggunaan
1. Buka **WatchNavi Bridge** di HP dan aktifkan kedua izin (**Akses Notifikasi** & **Kirim Notifikasi**).
2. Buka aplikasi **Mi Fitness → Perangkat → Notifikasi Aplikasi**:
   - **Aktifkan** `WatchNavi Bridge`
   - **Nonaktifkan** `Maps` (agar notifikasi tidak muncul ganda).
3. Tekan **Kirim Tes Navigasi ke Jam** untuk menguji tampilan dan getaran di Redmi Watch 5 Active, atau langsung mulai navigasi di Google Maps.
