# 0192_PawonRisra (Android)

Aplikasi mobile e-commerce dan manajemen operasional UMKM **Pawon Risra** berbasis Kotlin & Jetpack Compose (MVVM, Material Design 3, Navigation Compose, Retrofit/OkHttp, Preferences DataStore, dan Coil — tanpa SQLite/Room).

- **Base URL API (Emulator):** `http://10.0.2.2:3000/api/`
- **Endpoint Utama:** `/auth`, `/categories`, `/products`, `/orders`, `/stock-movements`, `/users`
- **Akun Bawaan:**
  - Admin: `admin@pawonrisra.com` / `admin123`
  - Customer: `customer@pawonrisra.com` / `customer123`

## Linimasa Pengembangan
Berikut adalah linimasa pengembangan proyek **Pawon Risra** yang direkonstruksi secara riil berdasarkan riwayat *git commit*:

### 📅 Minggu 1 (9 Desember 2026 - 20 Desember 2026)
- **Inisialisasi & Setup Lingkungan**: Initial commit, serta penambahan dependensi Navigation Compose, ViewModel Compose, Retrofit, OkHttp, Preferences DataStore, dan Coil pada `libs.versions.toml` dan `app/build.gradle.kts` (`4ae29cd`, `1f4629d`, `cdd0ed1`).
- **Penyimpanan Sesi Lokal (DataStore)**: Pembuatan `TokenManager.kt` berbasis Preferences DataStore untuk membaca, menyimpan, dan menghapus sesi pengguna (`access_token`, `refresh_token`, `role`, `name`, `email`) (`236ca2c`, `8987ad9`, `a6fd328`).
- **Model & DTO Autentikasi**: Pembuatan model request dan response autentikasi di `AuthModels.kt` meliputi `LoginRequest`, `RegisterRequest`, `RefreshTokenRequest`, `UserDto`, `AuthResponse`, dan `RefreshResponse` (`20d79f7`, `35548ea`, `8ee006a`, `53a621a`).
- **Konfigurasi Networking & API Service**: Pembuatan interface `ApiService` untuk endpoint autentikasi (`/auth/register`, `/auth/login`, `/auth/refresh`) serta `RetrofitClient` dengan konfigurasi `AuthInterceptor` (Bearer token) dan `HttpLoggingInterceptor` (`7e98011`, `ac19cd8`).
- **Repository Autentikasi**: Implementasi `AuthRepository` untuk menangani alur login, registrasi, dan logout yang terintegrasi dengan `TokenManager` dan `RetrofitClient` (`24f9ced`, `41a5feb`), serta penghapusan file `AuthRepository.kt` lama/duplikat (`1d3bd21`).
- **State Management, Antarmuka Auth & Dokumentasi Awal**: Pembuatan `AuthViewModel` dan `AuthUiState` (`Idle`, `Loading`, `Success`, `Error`) berbasis `StateFlow`, perancangan antarmuka `LoginScreen` dan `RegisterScreen`, serta pembuatan dokumentasi awal `README.md` (`bf07601`, `ecd922e`, `f99891a`, `d30c02f`).

### 📅 Minggu 2 (26 Desember 2026)
- **Pembaruan UI & Navigasi**: Pembaruan `RegisterScreen`, serta implementasi `NavHost` dan integrasi `AuthViewModel` di `MainActivity` untuk navigasi berbasis peran (Admin & Customer) (`6fb48c9`, `90485c8`).
- **Lapisan Data Katalog & Endpoint CRUD**: Penambahan endpoint CRUD kategori (`/categories`) dan produk (`/products`) termasuk dukungan `@Multipart` di `ApiService`, pembuatan DTO `ProductModels` (`CategoryDto`, `CategoryRequest`, `ProductDto`, `ApiMessageResponse`), dan implementasi `CatalogRepository` dengan helper `safeApiCall` (`1009bf8`, `66078da`, `14c8796`).
- **State Management Katalog**: Pembuatan `CatalogViewModel` dan `CatalogUiState` dengan `StateFlow` untuk mengelola daftar kategori, produk, filter kategori, pencarian, detail produk, serta aksi tambah/hapus data (`7f71f82`).
- **Antarmuka Katalog Produk (Customer)**: Penambahan dependensi `material-icons-extended` di `libs.versions.toml` dan `app/build.gradle.kts`, serta implementasi `CustomerCatalogScreen` dengan fitur pencarian real-time, filter kategori (`FilterChip`), pemuatan gambar produk via Coil (`AsyncImage`), format harga Rupiah, dan informasi stok (`592027d`, `0316aab`, `bdd65d9`, `9f4192b`).

### 📅 Minggu 3 (29 Desember 2026 - 1 Januari 2027)
- **API, Data & Utilitas**:
  - Respons dibungkus `ApiDataResponse`, ditambah pencarian, `min_stock`, dan `attributes`; `getProductById` dihapus (`337b0d0`, `4a5a3d0`, `89e7d92`, `21998a8`).
  - `RetrofitClient` memakai `BuildConfig.BASE_URL`, logging mengikuti mode debug, dan tersedia `buildImageUrl` (`a23ad6e`, `fb6c0b5`, `ab82d7f`).
  - Penanganan error terpusat dengan `ApiException` dan `ApiErrorHelper` (`334f9a3`, `8fd6334`, `69da488`).
  - Teks dipindahkan ke string resource, ditambah `UiText` dan `formatRupiah` (`c0476ca`, `a14502a`, `32f91a1`, `7c67bd9`, `a7f3772`, `6860e09`, `5f689ea`).
- **Autentikasi**:
  - Field `role` dan `message`, fallback `role`, serta registrasi tanpa login otomatis (`5bf384c`, `5527cae`, `b71cf33`).
  - Status sukses login dan register dipisah, ditambah validasi email dan panjang kata sandi (`b7b6adc`, `c4925be`).
- **Katalog & Navigasi Dasar**:
  - `ProductDetailScreen` (`792372e`, `f89d75a`).
  - Perbaikan `CatalogViewModel` dan `CustomerCatalogScreen` (`e44b1c2`, `1666bb6`, `0c3dd10`, `d782c6f`).
  - Nested navigation graph dan `Routes` (`c9dd94f`, `136d611`).
- **Pemesanan Customer**:
  - Penambahan string resource keranjang, checkout, riwayat/detail pesanan, dan instruksi transfer bank (`f267e7e`, `35f332a`, `89e2ee7`, `ee6d8f0`), serta pembaruan nilai `bank_name_value` dan `bank_account_number_value` (`29ef212`).
  - Penambahan `formatOrderDate` di `FormatUtils` (`083b7e1`), model `OrderModels.kt` beserta `OrderStatus`, DTO pesanan, dan `toDisplayPairs` (`e2db2b4`, `d3f8476`, `9d811b7`, `2ab5ba1`), serta `FileStorageHelper` untuk penyimpanan bukti pembayaran (`5c43d03`, `7a41548`).
  - Penambahan endpoint pesanan di `ApiService` (`54d70a6`), implementasi `OrderRepository` (`5ce6a5a`, `3b60bc2`), dan `OrderViewModel` (`b926bfe`, `62d7698`).
  - Pembuatan `CartOrderScreen` (`33adbe6`, `63734d8`), `CustomerOrdersScreen` (`2478f99`, `005dbef`, `29973d5`), rute `CART_ORDER` dan `CUSTOMER_ORDERS` (`0009076`), integrasi `OrderViewModel` di `MainActivity` (`14b705d`), serta fitur tambah ke keranjang di `ProductDetailScreen` (`38777d7`).
- **Lapisan Data, API & Utilitas Admin**:
  - Penambahan string resource untuk aksi umum admin, Dashboard, Kategori, Produk, dan Stok (`4cb8fb4`, `58c259c`, `77ccbb0`, `b7f05bf`, `454f955`).
  - Penambahan `StockModels.kt` (`78f3205`, `a6677ca`), endpoint CRUD admin di `ApiService` (`4105a56`), `StockRepository` (`aa19a38`, `f1c279f`), fungsi `getAllOrders` di `OrderRepository` (`2bba2f7`), pembaruan `CatalogRepository` (`d176708`), serta penyimpanan & validasi gambar produk (`JPG`/`PNG`) di `FileStorageHelper` (`0ce4482`).
  - Penambahan komponen & utilitas bersama `AdminComponents` (`1ec81db`, `6da7ae3`) serta rute navigasi admin (`5959051`).
- **Dashboard & CRUDS Admin**:
  - **Dashboard Admin**: `AdminDashboardViewModel` (`5f99d3a`, `f96fe2f`) dan `AdminDashboardScreen` (`cacff63`, `85d8447`).
  - **Kelola Kategori**: `AdminCategoryViewModel` (`7afbaac`, `4a87437`) dan `AdminCategoriesScreen` (`d82307c`, `f265372`).
  - **Kelola Produk**: `AdminProductViewModel` (`518ed25`, `d2de837`) dan `AdminProductsScreen` (`1a540fd`, `f93fa10`).
  - **Kelola Stok**: `AdminStockViewModel` (`e20a1a0`, `264b1d2`), `AdminStockScreen` (`bd5e17a`, `99cde7c`), serta integrasi navigasi stok & `AdminStockViewModelFactory` di `MainActivity` (`68f47b2`).
  - Penambahan string resource fitur Kelola Pesanan dan Kelola Pengguna Admin (`2afe689`, `ec479a5`), string fallback error (`f286fb2`), serta string resource baru (`f1fab60`) di `strings.xml`.
  - Pembaruan `OrderModels` (`UpdateOrderStatusRequest`, `OrderUserDto`, dan field `user` opsional pada `OrderDto`) (`c51642d`), pembuatan `UserModels` (`cdfe705`, `2b17466`), penambahan endpoint pembaruan status/hapus pesanan dan CRUD pengguna admin di `ApiService` (`73c1ad1`), penambahan `updateOrderStatus` dan `deleteOrder` di `OrderRepository` (`8256ef9`), serta implementasi `UserRepository` (`a9e1581`, `da20bdf`).
  - **Kelola Pesanan**: `AdminOrderViewModel` & `AdminOrderViewModelFactory` (`d9f2e22`, `d8d0121`), `AdminOrdersScreen` dengan filter status, pratinjau bukti bayar, dan aksi status (`5381b1a`, `72ba0f4`), serta penggantian `stringResource` dan penambahan `orderStatusLabel` (`568b5ab`).
  - **Kelola Pengguna**: `AdminUserViewModel` (`40f3087`, `fdf334e`), `AdminUsersScreen` dengan proteksi akun aktif saat login (`ee90da2`, `c4bf71e`), serta penggunaan string resource untuk teks UI (`bd6968b`).
  - Integrasi navigasi rute `ADMIN_ORDERS` dan `ADMIN_USERS` di `Routes` (`8473860`), penghubungan menu di `AdminDashboardScreen` (`3214b67`), serta integrasi beserta `ViewModelFactory` di `MainActivity` (`281d166`).
- **Splash Screen, Refresh Token, Profil, Berkas Tersimpan, Refactoring & Konfigurasi Akhir**:
  - Penambahan `TokenAuthenticator` dengan refresh token otomatis, retry request, dan penanganan sesi kedaluwarsa di `RetrofitClient` (`62cea38`, `e2c128f`, `ac8d8e9`), serta pembaruan `TokenManager` untuk penyimpanan sesi, info pengguna, dan pembaruan access token (`51b874f`).
  - Penambahan dan implementasi `SplashScreen` dengan validasi sesi serta navigasi berbasis peran (`9fed3dc`, `4ee42ab`).
  - Penambahan dan implementasi `ProfileScreen` dengan info pengguna, navigasi berkas tersimpan, dan logout (`2b56381`, `d1a5ffb`), serta tombol profil di `AdminDashboardScreen` (`bd7c4fd`).
  - Penambahan fungsi daftar/hapus file dan model pendukung di `FileStorageHelper` (`61f2004`), serta `SavedFilesViewModel` (`7a5e0cf`, `551a99b`) dan `SavedFilesScreen` dengan filter kategori, pratinjau, hapus file, dan pemakaian `formatFileDate` (`2a26490`, `849de6c`, `24ea687`).
  - Penambahan rute `SPLASH`, `PROFILE`, dan `SAVED_FILES` di `Routes.kt` (`8c2685c`), integrasi navigasi serta penanganan sesi kedaluwarsa dan logout di `MainActivity` (`79104ed`), serta penambahan string resource splash, sesi, profil, berkas tersimpan (`6f2b1be`), dan `stock_product_option_format` (`b5bb54d`).
  - Penambahan `formatShortDate` dan `formatFileDate` serta ekstraksi `parseIsoInstant` di `FormatUtils` (`a781d25`), penggunaan `formatRupiah` dan `formatShortDate` di `AdminComponents` (`fd9e929`), serta pembersihan file gambar saat error di `AdminProductViewModel` (`1fadf1d`).
  - Pengelolaan job coroutine dan ekstraksi konstanta pesan error (`6fc18ec`, `ad595a7`), serta penghapusan fungsi `addCategory`, `deleteCategory`, dan `deleteProduct` di `CatalogViewModel` (`bb7be49`).
  - Pembersihan file bukti pembayaran saat upload gagal/dibatalkan (`42d6769`), serta implementasi search debounce, pencegahan aksi duplikat, dan pembersihan state di `OrderViewModel` (`52de863`).
  - Perbaikan state pencarian dan logika tombol di `CustomerOrdersScreen` (`4374fd5`), penambahan label jenis mutasi stok dan pembaruan format pilihan produk di `AdminStockScreen` (`97f1e3f`), serta penggunaan `ProductDto.DEFAULT_MIN_STOCK` di `StockRepository` (`8af1412`).
  - Pembaruan `targetSdk` menjadi `36` di `app/build.gradle.kts` (`5392164`) serta integrasi peningkatan pengalaman pengguna pada Splash, Profil, dan Berkas Tersimpan (`0e40d7b`).
- **Validasi Ukuran File, Perbaikan Atribut, Konstanta & Dokumentasi Akhir**:
  - Pembaruan linimasa dan struktur dokumentasi `README.md` (`dce3e2d`, `d02e9ae`).
  - Penambahan validasi ukuran file maksimum dan `FileTooLargeException` di `FileStorageHelper` (`e0c9c3c`), penanganan error `FileTooLargeException` di `AdminProductViewModel` (`dfbdf68`) dan `OrderViewModel` (`0e1b7cc`), serta penambahan string resource `error_image_too_large` (`bb12016`).
  - Pembaruan `extraAttributes` menjadi `emptyMap` saat bernilai null di `CatalogRepository` (`493720e`), serta ekstraksi konstanta kunci JSON dan nilai default di `StockRepository` (`b1d188c`).