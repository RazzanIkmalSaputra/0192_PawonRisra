# 0192_API_PawonRisra

Backend REST API Pawon Risra (Node.js, Express 5, Sequelize 6, PostgreSQL `pawon_risra`, JWT + RBAC, upload JPG/JPEG/PNG maks. 2 MB).

- Base URL Lokal: `http://localhost:3000/api` | Emulator Android: `http://10.0.2.2:3000/api`
- Akun bawaan: `admin@pawonrisra.com` / `admin123` & `customer@pawonrisra.com` / `customer123`
- Cakupan: 7 tabel ERD, 26 endpoint (`auth`, `categories`, `products`, `orders`, `stock-movements`, `users`).

Berikut adalah linimasa pengembangan proyek **Pawon Risra** (`0192_API_PawonRisra`) yang direkonstruksi secara riil berdasarkan riwayat *git commit*:

📅 Minggu 1 (9 Desember 2026)
Inisialisasi & Setup Lingkungan ( 4ad9680, 253988d ): Inisialisasi struktur proyek backend dan dependensi Node.js/Express serta penambahan konfigurasi koneksi database PostgreSQL (pawon_risra).

Basis Data & Model ERD ( ffa8468, 44c4d8a, 202cd33, 82faa7d, eab1cf6, 9d6caa9, 8827a80, 47b104b ): Pembuatan tujuh model tabel basis data (users, products, categories dengan kolom atribut dinamis, product_attributes, orders, order_items, stock_movements) beserta relasi antar tabel sesuai ERD.

Server Utama & Sinkronisasi Basis Data ( e6feae3 ): Pembuatan titik masuk Express (src/index.js) dan sinkronisasi otomatis tujuh tabel ERD ke PostgreSQL.

📅 Minggu 2 (10 Desember 2026)
Sistem Autentikasi, RBAC & Akun Bawaan ( 8c13f74, c9511db, a97b045, e8fa4bc, dfe97fa, ee3b7b3 ): Implementasi middleware validasi token JWT dan peran pengguna (authMiddleware.js), controller autentikasi (registrasi, login, refresh token), rute /api/auth, seeder otomatis akun bawaan Admin & Customer, serta refaktor impor dan inisialisasi server.

Manajemen Kategori Camilan (CRUDS 1) ( cbe3036, 483d389, efe20f1, 731a36c ): Implementasi controller CRUD kategori camilan dengan validasi relasi produk, penambahan rute /api/categories (akses GET wajib login untuk Admin & Customer, sedangkan mutasi khusus Admin), serta pendaftaran endpoint kategori ke server utama.

📅 Minggu 3 (20 Desember 2026)
Manajemen Produk & Upload Foto (CRUDS 2) ( 4a9342e, 9e13067, d26a025, 40c2070, 672a640 ): Konfigurasi Multer untuk upload foto produk (multipart/form-data), pendaftaran rute /api/products ke server utama, serta penyesuaian modul produk dengan spesifikasi SRS.

Manajemen Pesanan & Verifikasi Pembayaran (CRUDS 3) ( 7c56012 ): Implementasi modul API /api/orders beserta sinkronisasi stok sesuai SRS.

Manajemen Stok & Riwayat Mutasi (CRUDS 4) ( 29ace0c ): Implementasi CRUD /api/stock-movements khusus Admin untuk pencatatan mutasi MASUK/KELUAR dan penyesuaian stok otomatis sesuai SRS.

Manajemen Akun Pengguna & Perbaikan (CRUDS 5) ( bd8a4c4, 57a3a81 ): Implementasi CRUD /api/users khusus Admin beserta validasi status Aktif/Nonaktif, serta penghapusan kolom createdAt/updatedAt pada GET /api/users agar sesuai Kamus Data SRS.

Dokumentasi & Progress Mingguan ( 0495774, d817390 ): Penambahan ringkasan progres mingguan serta pelengkapan dokumentasi REST API dan weekly progress pada README.md sesuai SRS.

📅 Minggu 4 (28-1 Desember 2026)
Penyelarasan Fitur & Kontrol Akses SRS ( ca00cb8, f952659, 8480b1b, d9da82d, c219cc4, cc0631e ): Penambahan fitur pencarian pada GET /api/categories, pembatasan format gambar hanya JPG/JPEG/PNG (menghapus webp), pemasangan middleware isCustomer pada rute pesanan, pemasangan verifyToken pada GET /api/categories, serta penyederhanaan aturan .gitignore untuk direktori uploads/.

Pembersihan, Refaktor & Validasi Email ( 68e1015, 610e86a, 63ecc47, 2e96c4a, 81e668e ): Penghapusan endpoint non-SRS GET /api, penambahan validasi format & normalisasi email pada registrasi/login, serta penambahan pengecekan stock_movements saat penghapusan produk.

Pemulihan Modul & Validasi Akhir ( f07ddb2, 2c7f028, c4f716b, 8ff3e0d, 65ed98a, 55dc155, dd588a7 ): Pemulihan penuh modul orderController dan userController, penambahan global error handler Multer/JSON (400), penguatan validasi bilangan bulat, alamat pengiriman, penggabungan item duplikat, harga, stok, dan min_stock pada orderController, productController, dan stockMovementController, serta penyusunan ulang bagian progres mingguan pada README.md.

Pembaruan Dokumentasi & Penambahan Field created_at ( 33fdbc6, 362de6b, f3dde2c ): Penambahan informasi dasar API dan penyusunan ulang bagian progres mingguan pada README.md, serta penambahan field created_at dengan nilai default pada model Order dan StockMovement untuk mencatat waktu pembuatan pesanan dan pergerakan stok.