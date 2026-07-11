# VibeShort - Dokumentasi Instalasi, Konfigurasi, dan Pemeliharaan Sistem

Aplikasi **VibeShort** dirancang dengan standar industri modern yang menyerupai TikTok. Aplikasi ini dibangun menggunakan **Native Android Jetpack Compose + Kotlin** yang mengimplementasikan **Clean Architecture (MVVM)**, serta mendukung integrasi cloud penuh menggunakan **Google Firebase** dengan sistem **Local Offline Room Database Fallback**.

Sistem lokal offline menjamin aplikasi dapat langsung dijalankan dan dimainkan dengan mulus di Streaming Emulator AI Studio tanpa hambatan jaringan, sementara kode integrasi Firebase tetap tertulis secara nyata (real) dan siap diaktifkan seketika berkas konfigurasi Firebase ditambahkan.

---

## 1. Struktur Proyek (Clean MVVM Architecture)

Proyek ini terorganisasi dengan sangat rapi dan modular:

*   **`com.example.data`**
    *   `Models.kt`: Berisi deklarasi entitas database Room untuk `UserEntity`, `VideoEntity`, `CommentEntity`, `ChatMessageEntity`, `NotificationEntity`, dan `ReportEntity`.
    *   `VibeDatabase.kt`: Deklarasi `RoomDatabase` lokal lengkap dengan anotasi `@Dao` dan kueri reaktif menggunakan Kotlin `Flow`.
    *   `VibeRepository.kt`: Abstraksi data pusat yang mengelola sinkronisasi antara Google Firebase (Auth, Firestore, Storage, Cloud Messaging) dengan basis data lokal Room. Menyediakan inisialisasi data benih (seed data) otomatis saat pertama kali dijalankan.
*   **`com.example.ui`**
    *   `VibeViewModel.kt`: Mesin logika bisnis aplikasi yang mengekspos state fungsional menggunakan `StateFlow`. Mengelola aksi-aksi penting seperti posting komentar, pengunggahan video dengan progress bar, pengiriman chat real-time, penambahan follow, pencarian hashtag trending, dan moderasi laporan admin.
    *   `theme/`: Mengatur desain Material 3, skema warna gelap neon dinamis khas TikTok, tipografi, dan konfigurasi status bar full-bleed.
    *   `screens/`
        *   `MainScreen.kt`: Halaman navigasi utama yang mengintegrasikan panel tab (Beranda, Temukan, Unggah, Pesan, Profil).
        *   `FeedScreen.kt`: Tampilan video feed vertikal full-screen dengan scroll tanpa batas, animasi flying hearts saat double tap, menu komentar bottom-sheet, tombol bagikan, simpan, dan modal laporan video.
        *   `SearchScreen.kt`: Panel pencarian modern untuk akun, video, hashtag trending, dan rekomendasi kreator populer.
        *   `UploadScreen.kt`: Simulator perekaman kamera video, seleksi filter estetika (Vintage, Cinematic, Cyberpunk, Glow), pemilih musik latar belakang, caption, hashtag, dan progress bar pengunggahan interaktif.
        *   `ChatScreen.kt`: Fitur chat pribadi terintegrasi dengan indikator online, indikator sedang mengetik, status dibaca (read receipt), dan fitur pengiriman lampiran gambar/video.
        *   `ProfileScreen.kt`: Tampilan profil kreator lengkap dengan grid video buatan, daftar video disukai, tab video disimpan, dan dialog pembaruan profil yang reaktif.
        *   `AdminScreen.kt`: Dashboard moderasi admin untuk meninjau laporan konten, menghapus video pelanggaran secara langsung, melakukan penangguhan (banned) pengguna, dan grafik statistik platform.
        *   `AuthScreen.kt`: Layar login dan registrasi interaktif yang mendukung Email, autentikasi nomor telepon, pemulihan kata sandi, serta login alternatif dengan Google.

---

## 2. Konfigurasi Google Firebase

Untuk menghubungkan aplikasi VibeShort secara penuh ke konsol Firebase Anda:

1.  **Daftarkan Aplikasi di Konsol Firebase**:
    *   Buka [Firebase Console](https://console.firebase.google.com/).
    *   Buat proyek baru, lalu tambahkan aplikasi Android.
    *   Masukkan package name / applicationId Anda: `com.aistudio.vibeshort.vskpwy`.
2.  **Unduh Berkas Konfigurasi**:
    *   Unduh berkas `google-services.json` yang diberikan oleh konsol Firebase.
    *   Letakkan berkas tersebut langsung di dalam direktori `/app/` pada proyek ini.
3.  **Aktifkan Layanan Firebase di Konsol**:
    *   **Firebase Authentication**: Aktifkan metode masuk Email/Kata Sandi, Google, dan Telepon.
    *   **Cloud Firestore**: Aktifkan database dalam Mode Produksi atau Mode Pengujian, lalu terapkan Aturan Keamanan (Security Rules).
    *   **Firebase Storage**: Aktifkan penyimpanan untuk berkas video, thumbnail, dan foto avatar.
    *   **Firebase Cloud Messaging (FCM)**: Aktifkan notifikasi push.
4.  **Aturan Keamanan Firebase (Firebase Security Rules)**:
    Terapkan aturan berikut di tab Rules Cloud Firestore untuk menjamin keamanan data:
    ```javascript
    rules_version = '2';
    service cloud.firestore {
      match /databases/{database}/documents {
        match /users/{userId} {
          allow read: if true;
          allow write: if request.auth != null && request.auth.uid == userId;
        }
        match /videos/{videoId} {
          allow read: if true;
          allow write: if request.auth != null;
          allow delete: if request.auth != null && (resource.data.userId == request.auth.uid || get(/databases/$(database)/documents/users/$(request.auth.uid)).data.isAdmin == true);
        }
        match /comments/{commentId} {
          allow read: if true;
          allow write: if request.auth != null;
        }
        match /chats/{msgId} {
          allow read, write: if request.auth != null && (resource.data.senderId == request.auth.uid || resource.data.receiverId == request.auth.uid);
        }
      }
    }
    ```

---

## 3. Panduan Instalasi dan Deployment Developer

### Prasyarat Pengembangan Lokal
*   Java Development Kit (JDK) 11 atau versi di atasnya.
*   Android Studio (versi terbaru disarankan, misalnya Ladybug atau Koala).
*   Koneksi internet untuk mengunduh dependensi Gradle secara otomatis.

### Langkah Menjalankan Aplikasi di Android Studio
1.  **Kloning atau Ekstrak Berkas Proyek**: Buka direktori proyek VibeShort di komputer Anda.
2.  **Buka Proyek**: Jalankan Android Studio, pilih **Open**, lalu pilih folder root proyek VibeShort.
3.  **Sinkronisasi Gradle**: Android Studio akan mendeteksi `build.gradle.kts` dan menyinkronkan seluruh dependensi (Jetpack Compose, Room, Coil, Firebase, Navigasi) secara otomatis.
4.  **Jalankan Emulator / Perangkat Fisik**: Hubungkan perangkat Android atau jalankan Android Virtual Device (AVD). Klik tombol **Run (ikon play hijau)** di bar atas Android Studio untuk mengompilasi dan menginstal berkas APK ke perangkat.

### Cara Menghasilkan File APK Rilis (Build APK)
Untuk membagikan aplikasi atau mengunggahnya ke Google Play Store:
1.  Di Android Studio, buka menu **Build** > **Generate Signed Bundle / APK...**.
2.  Pilih **APK** atau **Android App Bundle (AAB)** untuk publikasi Play Store.
3.  Pilih keystore rilis Anda atau buat baru, lengkapi kata sandi kunci, lalu klik **Next**.
4.  Pilih build tipe **release** dan klik **Create**. File APK rilis yang optimal akan tersimpan di direktori `/app/release/`.

---

## 4. Panduan Pemeliharaan Sistem Masa Depan

Aplikasi ini menggunakan pola desain yang sangat bersih (Clean Code) sehingga sangat mudah dipelihara dan dikembangkan lebih lanjut:

1.  **Menambahkan Fitur Video Baru**:
    *   Jika ingin mengintegrasikan pemutaran video dinamis menggunakan ExoPlayer/Media3 rill, Anda tinggal mengubah baris pemutar video di `FeedScreen.kt` dengan komponen `AndroidView` yang membungkus `PlayerView` bawaan ExoPlayer, lalu menyambungkan berkas URL video cloud dari Firebase Storage.
2.  **Menambahkan Fitur AI / Rekomendasi Pintar**:
    *   Gunakan dependensi `libs.firebase.ai` yang sudah terpasang di `build.gradle.kts` untuk memanggil kecerdasan buatan Gemini secara lokal/server-side guna memprediksi tag video yang cocok secara otomatis berdasarkan caption yang diketik pengguna di `UploadScreen.kt`.
3.  **Pemantauan Laporan Konten (Moderasi)**:
    *   Panel admin di `AdminScreen.kt` terhubung langsung secara reaktif dengan basis data. Jika pengguna melaporkan video di menu Beranda, laporan akan langsung masuk ke panel admin secara instan. Admin dapat menghapus video bermasalah secara permanen dengan sekali klik.

---
*Dokumentasi ini ditulis sebagai panduan menyeluruh bagi developer dan administrator sistem VibeShort.*
