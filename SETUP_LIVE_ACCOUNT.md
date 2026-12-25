# Panduan Mengaktifkan Akun Riil Live (Firebase) di CuitCuit

Aplikasi CuitCuit saat ini sudah diatur agar:
- **Selalu dimulai dari layar Login/Daftar (`AuthScreen`)** pada instalasi baru.
- **Tidak lagi menyuntikkan kontak dummy** (`Budi Santoso`, `Siti Rahma`, `Ahmad Fauzi`, `SecureBot AI`).
- **Saldo awal koin dimulai dari `0`** dan riwayat transaksi dimulai kosong.

Untuk membuat autentikasi akun, daftar kontak, pesan, panggilan, grup/FP, dan dompet benar-benar **live lintas perangkat**, sambungkan ke proyek Firebase Anda sendiri:

## Langkah 1 — Buat Proyek Firebase
1. Buka [Firebase Console](https://console.firebase.google.com/) dan buat proyek baru (mis. **CuitCuit**).
2. Tambahkan aplikasi Android dengan package name:
   `com.aistudio.securechat.appx`
3. Unduh file **`google-services.json`** dan letakkan di dalam folder:
   `app/google-services.json`

## Langkah 2 — Aktifkan Authentication & Firestore
Di Firebase Console:
1. **Authentication → Sign-in method**:
   - Aktifkan **Google** (tambahkan SHA-1 debug & release dari Android Studio).
   - Aktifkan **Email/Password** (untuk login dan reset kata sandi email).
   - Aktifkan **Phone** (untuk verifikasi OTP nomor HP).
2. **Firestore Database**:
   - Buat database dalam mode *Production* (atau *Test* saat pengembangan).
   - Struktur koleksi yang disarankan: `users`, `chats/{chatId}/messages`, `groups`, `calls`, `wallet_transactions`.

## Langkah 3 — Aktifkan Dependensi di `app/build.gradle.kts`
Hapus tanda komentar (`//`) pada baris 109–116 di `app/build.gradle.kts`:
```kotlin
implementation(libs.firebase.firestore)
implementation(libs.firebase.auth)
implementation(libs.androidx.credentials)
implementation(libs.androidx.credentials.play.services)
implementation(libs.googleid)
```
Tambahkan juga plugin Google Services jika belum ada di `build.gradle.kts` root dan `app/build.gradle.kts`, lalu klik **Sync Now** di Android Studio.

## Langkah 4 — Verifikasi Status di Aplikasi
Helper `LiveBackendConfig.isFirebaseConfigured(context)` di `app/src/main/java/com/example/utils/LiveBackendConfig.kt` otomatis mendeteksi apakah `google-services.json` sudah terbaca oleh build.
