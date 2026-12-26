
Progress Mingguan (Weekly Progress)

Berikut adalah linimasa pengembangan proyek Pawon Risra yang direkonstruksi secara riil berdasarkan riwayat git commit:

📅 Minggu 1 (9 Desember 2026 - 20 Desember 2026)

Inisialisasi & Setup Lingkungan ( 4ae29cd , 1f4629d , cdd0ed1 ): Initial commit, serta penambahan dependensi Navigation Compose, ViewModel Compose, Retrofit, OkHttp, Preferences DataStore, dan Coil pada libs.versions.toml dan app/build.gradle.kts.

Penyimpanan Sesi Lokal (DataStore) ( 236ca2c , 8987ad9 , a6fd328 ): Pembuatan TokenManager.kt berbasis Preferences DataStore untuk membaca, menyimpan, dan menghapus sesi pengguna (access_token, refresh_token, role, name, email).

Model & DTO Autentikasi ( 20d79f7 , 35548ea , 8ee006a , 53a621a ): Pembuatan model request dan response autentikasi di AuthModels.kt meliputi LoginRequest, RegisterRequest, RefreshTokenRequest, UserDto, AuthResponse, dan RefreshResponse.

Konfigurasi Networking & API Service ( 7e98011 , ac19cd8 ): Pembuatan interface ApiService untuk endpoint autentikasi (/auth/register, /auth/login, /auth/refresh) serta RetrofitClient dengan konfigurasi AuthInterceptor (Bearer token) dan HttpLoggingInterceptor.

Repository Autentikasi ( 24f9ced , 41a5feb , 1d3bd21 ): Implementasi AuthRepository untuk menangani alur login, registrasi, dan logout yang terintegrasi dengan TokenManager dan RetrofitClient.

State Management, Antarmuka Auth & Dokumentasi Awal ( bf07601 , ecd922e , f99891a , d30c02f ): Pembuatan AuthViewModel dan AuthUiState (Idle, Loading, Success, Error) berbasis StateFlow, perancangan antarmuka LoginScreen dan RegisterScreen, serta pembuatan dokumentasi awal README.md.

📅 Minggu 2 (26 Desember 2026)

Pembaruan UI & Navigasi ( 6fb48c9 , 90485c8 ): Pembaruan RegisterScreen, serta implementasi NavHost dan integrasi AuthViewModel di MainActivity untuk navigasi berbasis peran (Admin & Customer).

Lapisan Data Katalog & Endpoint CRUD ( 1009bf8 , 66078da , 14c8796 ): Penambahan endpoint CRUD kategori (/categories) dan produk (/products) termasuk dukungan @Multipart di ApiService, pembuatan DTO ProductModels (CategoryDto, CategoryRequest, ProductDto, ApiMessageResponse), dan implementasi CatalogRepository dengan helper safeApiCall.

State Management Katalog ( 7f71f82 ): Pembuatan CatalogViewModel dan CatalogUiState dengan StateFlow untuk mengelola daftar kategori, produk, filter kategori, pencarian, detail produk, serta aksi tambah/hapus data.

Antarmuka Katalog Produk (Customer) ( 592027d , 0316aab , bdd65d9 , 9f4192b ): Penambahan dependensi material-icons-extended di libs.versions.toml dan app/build.gradle.kts, serta implementasi CustomerCatalogScreen dengan fitur pencarian real-time, filter kategori (FilterChip), pemuatan gambar produk via Coil (AsyncImage), format harga Rupiah, dan informasi stok.

Sinkronisasi Repository ( 0cc565a ): Merge perubahan dari remote branch origin/master.