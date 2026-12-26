## Progress Mingguan (Weekly Progress)

Berikut adalah linimasa pengembangan proyek **Pawon Risra (Android App)** yang disusun berdasarkan riwayat *git commit*:

### 📅 Minggu 3
* **Inisialisasi & Setup Proyek** (`commit1`, `commit2`): Setup proyek Android Kotlin dengan Jetpack Compose, konfigurasi dependensi di `libs.versions.toml` dan `build.gradle.kts` (Navigation Compose, ViewModel, Retrofit, Gson, OkHttp, Preferences DataStore, Coil), serta izin `INTERNET` dan `usesCleartextTraffic` pada `AndroidManifest.xml`.
* **Pondasi Data & Networking Auth** (`commit3`, `commit4`): Pembuatan `TokenManager` berbasis Preferences DataStore untuk manajemen sesi (`access_token`, `refresh_token`, `role`, `name`, `email`), DTO `AuthModels`, interface `ApiService` (endpoint `/auth/register`, `/auth/login`, `/auth/refresh`), dan `RetrofitClient` dengan interceptor Bearer token.
* **Sistem Autentikasi & Navigasi** (`commit5`, `commit6`): Implementasi `AuthRepository`, `AuthViewModel` berbasis `StateFlow`, halaman `LoginScreen`, `RegisterScreen`, serta konfigurasi `NavHost` di `MainActivity` untuk navigasi berbasis *role* (`Admin` & `Customer`).

### 📅 Minggu 4
* **Lapisan Data Katalog & Endpoint CRUD** (`commit7`, `commit8`): Pembuatan DTO `ProductModels` (`CategoryDto`, `CategoryRequest`, `ProductDto`, `ApiMessageResponse`), penambahan endpoint CRUD kategori (`/categories`) dan produk (`/products`) termasuk dukungan `@Multipart` upload gambar pada `ApiService`, serta `CatalogRepository` dengan `safeApiCall`.
* **State Management Katalog** (`commit9`): Pembuatan `CatalogViewModel` dan `CatalogUiState` dengan `StateFlow` untuk mengelola daftar kategori, produk, filter, pencarian, detail produk, serta aksi tambah/hapus data.
* **Antarmuka Katalog Produk (Customer)** (`commit10`, `commit11`): Pembuatan `CustomerCatalogScreen` dengan fitur pencarian *real-time*, filter kategori (`FilterChip`), daftar produk dengan pemuatan gambar via Coil (`AsyncImage`), format harga Rupiah, informasi stok, tombol keluar, serta integrasi ke `MainActivity`.
