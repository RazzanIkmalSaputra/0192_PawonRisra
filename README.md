Pada minggu ke-4, fokus pengembangan adalah menyiapkan pondasi proyek Android menggunakan **Kotlin**, **Jetpack Compose**, arsitektur **MVVM**, serta mengintegrasikan fitur **Autentikasi (Login & Register)** ke backend Node.js/Express (`http://10.0.2.2:3000/api/`).

### Fitur & Komponen yang Diselesaikan
- **Konfigurasi Dependensi & Manifest**:
  - Menambahkan library Navigation Compose, ViewModel Compose, Retrofit, Gson, OkHttp, Preferences DataStore, dan Coil melalui `libs.versions.toml` dan `build.gradle.kts`.
  - Mengaktifkan izin `INTERNET` dan `android:usesCleartextTraffic="true"` di `AndroidManifest.xml` untuk akses HTTP lokal dari Android Emulator.
- **Lapisan Data & Networking (`data/`)**:
  - `TokenManager.kt` — Penyimpanan sesi pengguna (`access_token`, `refresh_token`, `role`, `name`, `email`) secara persisten menggunakan **Preferences DataStore**.
  - `AuthModels.kt` — DTO untuk request & response autentikasi (`LoginRequest`, `RegisterRequest`, `RefreshTokenRequest`, `UserDto`, `AuthResponse`, `RefreshResponse`).
  - `ApiService.kt` — Interface Retrofit untuk endpoint `/api/auth/register`, `/api/auth/login`, dan `/api/auth/refresh`.
  - `RetrofitClient.kt` — Konfigurasi Retrofit + OkHttp dengan `authInterceptor` (Bearer token) dan `loggingInterceptor`.
  - `AuthRepository.kt` — Penghubung antara API service dan DataStore dengan penanganan pesan error.
- **Antarmuka Pengguna & Navigasi (`ui/auth/` & `MainActivity.kt`)**:
  - `AuthViewModel.kt` — Pengelolaan *state* UI (`Idle`, `Loading`, `Success`, `Error`) menggunakan `StateFlow`.
  - `LoginScreen.kt` & `RegisterScreen.kt` — Halaman login dan registrasi akun customer.
  - `MainActivity.kt` — Setup `NavHost` dengan pengalihan halaman berbasis peran (`Admin` → Dashboard Admin, `Customer` → Beranda Customer).
