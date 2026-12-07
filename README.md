# BreakDownMachine — Android Maintenance OS

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.02.01-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![Navigation 3](https://img.shields.io/badge/Navigation%203-1.0.1-3DDC84?style=flat-square&logo=android&logoColor=white)
![Hilt](https://img.shields.io/badge/Dagger%20Hilt-2.59.2-EA4335?style=flat-square)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24-brightgreen?style=flat-square)
![Target SDK](https://img.shields.io/badge/Target%20SDK-37-brightgreen?style=flat-square)

**BreakDownMachine (Maintenance OS)** adalah aplikasi Android native berbasis **Kotlin** dan **Jetpack Compose** untuk mendigitalisasi alur manajemen kerusakan mesin industri (*machine breakdown & maintenance workflow*) secara *real-time* — mulai dari pelaporan kerusakan di lini produksi, penjadwalan perbaikan, evaluasi keselamatan kerja digital **KYT (*Kiken Yochi Training*)**, pemantauan log perbaikan, hingga analitik MTTR dan ekspor laporan Excel (`.xlsx`).

Aplikasi ini berperan sebagai klien mobile yang terintegrasi dengan layanan **REST API (.NET Web API)**.

---

## Daftar Isi

- [Fitur Utama](#-fitur-utama)
- [Alur Kerja Operasional & Role (RBAC)](#-alur-kerja-operasional--role-rbac)
- [Arsitektur & Sorotan Teknis](#-arsitektur--sorotan-teknis)
- [Tech Stack](#-tech-stack)
- [Struktur Proyek](#-struktur-proyek)
- [Pengujian (Testing)](#-pengujian-testing)
- [Cara Menjalankan Proyek](#-cara-menjalankan-proyek)
- [Kontak](#-kontak)

---

## Fitur Utama

- **Autentikasi & Manajemen Sesi Aman**:
  - Login, registrasi mandiri berbasis peran/unit kerja/lini produksi, dan aktivasi akun oleh `SuperAdmin`.
  - Refresh JWT *access token* otomatis secara *thread-safe* tanpa kehilangan request yang sedang berjalan.
  - Pengaturan alamat server API secara dinamis langsung dari layar Login, lengkap dengan resolusi otomatis host lokal (`127.0.0.1` vs `10.0.2.2`).
- **Role-Based Access Control (RBAC)**:
  - Navigasi drawer, hak akses layar, dan aksi operasional disesuaikan secara ketat untuk 6 peran pengguna aktif (`SuperAdmin`, `Admin`, `LeaderProduction`, `ManagerProduction`, `LeaderMaintenance`, `ManagerMaintenance`) serta entitas `Technician`.
- **Alur Perbaikan Mesin End-to-End & KYT Digital**:
  - Pelaporan kerusakan mesin berstatus *Operasional*.
  - Penjadwalan perbaikan dengan pemilih tanggal & waktu WIB (otomatis dikonversi ke UTC ISO-8601).
  - Pengisian & peninjauan dokumen keselamatan **KYT** yang mencakup penunjukan teknisi, *checklist bitwise* 7 kategori potensi bahaya (*Dangerous Mode*), analisis masalah, tindakan perbaikan, serta 3 tahapan kontrol keselamatan (*Persiapan, Pelaksanaan, Konfirmasi*).
  - Pencatatan log perbaikan (*Repair Log*) hingga konfirmasi perbaikan selesai.
- **Dashboard Analitik & Ekspor Excel**:
  - Visualisasi data kustom menggunakan Jetpack Compose `Canvas` (tanpa library chart eksternal): *Donut Chart* status mesin, *Area/Line Chart* tren kerusakan, serta *Horizontal Bar Chart* kerusakan per lini, total waktu perbaikan (Lapor–Selesai), dan waktu pengerjaan teknisi (KYT–Selesai).
  - Filter periode (`Hari Ini`, `7 Hari Terakhir`, `1 Bulan`, `6 Bulan`, `1 Tahun`) dan batas `Top 5 / 10 / 20`.
  - Streaming unduhan laporan Excel (`.xlsx`) berdasarkan rentang tanggal melalui `MediaStore` / `FileProvider` dengan aksi buka langsung (*Open Intent*).
- **Notifikasi Real-Time & Deep-Linking**:
  - *Foreground polling* otomatis setiap 15 detik untuk jumlah notifikasi belum dibaca & akun menunggu verifikasi.
  - Notifikasi *in-app snackbar* dan navigasi *deep-link* dari detail notifikasi langsung menuju layar operasional terkait.
- **UI/UX Modern**:
  - Desain Material 3 adaptif dengan dukungan **Light Mode & Dark Mode** (*persisted* di DataStore), *Edge-to-Edge layout*, *Pull-to-Refresh*, dan banner status jaringan online/offline secara *real-time*.

---

## Alur Kerja Operasional & Role (RBAC)

### Siklus Status Mesin

```mermaid
flowchart LR
    A["Mesin Operasional"] -->|"LeaderProduction: Lapor Kerusakan"| B["Status: Rusak"]
    B -->|"ManagerProduction: Tolak Laporan"| A
    B -->|"ManagerProduction: Buat Jadwal"| C["Status: Pending"]
    C -->|"LeaderMaintenance: Tolak Jadwal"| B
    C -->|"LeaderMaintenance: Buat Form KYT"| D["Status: Pemeriksaan"]
    D -->|"ManagerMaintenance: Setujui KYT"| E["Status: Perbaikan"]
    E -->|"LeaderMaintenance: Selesai Perbaikan"| A
```

> Jika **KYT ditolak** oleh `ManagerMaintenance`, jadwal tetap berada di tahap pemeriksaan tanpa KYT aktif sehingga `LeaderMaintenance` dapat mengajukan ulang KYT atau menolak jadwal kembali ke status `Rusak`.

### Matriks Hak Akses (RolePermissions)

| Fitur / Layar | SuperAdmin | Admin | Leader Production | Manager Production | Leader Maintenance | Manager Maintenance |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Dashboard Analitik** | — | ✅ | ✅ | ✅ | ✅ | ✅ |
| **Export Laporan Excel (`.xlsx`)** | — | — | — | — | — | ✅ |
| **Master Data (Unit, Lini, Mesin)** | ✅ | ✅ | — | — | — | — |
| **Manajemen User & Verifikasi Akun** | ✅ | — | — | — | — | — |
| **Daftar Teknisi** | ✅ *(CRUD)* | ✅ *(View)* | — | — | ✅ *(View)* | ✅ *(View)* |
| **Lapor Kerusakan Mesin** | — | — | ✅ | — | — | — |
| **Penjadwalan Perbaikan** | — | — | ✅ *(View)* | ✅ *(Manage)* | — | — |
| **Persetujuan Jadwal & Buat KYT** | — | — | — | — | ✅ | — |
| **Review / ACC Dokumen KYT** | — | — | — | — | ✅ *(Edit/Hapus Pending)* | ✅ *(Approve/Reject)* |
| **Log & Konfirmasi Perbaikan Selesai** | — | — | — | — | ✅ *(Complete)* | ✅ *(View)* |
| **Notifikasi & Profil Mandiri** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |

---

## Arsitektur & Sorotan Teknis

Proyek ini menerapkan **Feature-based Clean Architecture** dengan pola **MVVM** dan **Unidirectional Data Flow (UDF)** menggunakan `StateFlow`:

1. **Single-Flight Thread-Safe Token Refresh (`TokenAuthenticator.kt` & `NetworkModule.kt`)**
   - Menggunakan dua instance Retrofit/OkHttp terpisah (`@MainRetrofit` dan `@RefreshRetrofit`) untuk mencegah *circular dependency* saat menyegarkan token.
   - Menggunakan mekanisme `synchronized(refreshLock)` agar beberapa request yang menerima `401 Unauthorized` secara bersamaan hanya memicu **satu kali** panggilan `/api/v1/auth/refresh`, sementara request lain menggunakan token baru hasil refresh tersebut.
2. **Dynamic Base URL & Smart Local Host Resolution (`DynamicBaseUrlInterceptor.kt`)**
   - Memungkinkan perubahan endpoint backend saat *runtime* dan secara otomatis mendeteksi ketersediaan port antara `127.0.0.1` (`adb reverse`) dan `10.0.2.2` (bridge emulator), serta dilengkapi `ProxySelector` lokal dan DNS prioritas IPv4.
3. **Type-Safe Navigation dengan Jetpack Navigation 3 (`AppNavigation.kt` & `AppRoutes.kt`)**
   - Menggunakan `@Serializable sealed interface AppNavKey : NavKey`, `NavDisplay`, serta `rememberViewModelStoreNavEntryDecorator` untuk manajemen *lifecycle* ViewModel per destinasi, dipadukan dengan guard `RolePermissions`.
4. **Pagination Hibrida & Penanganan Error Terstruktur**
   - *Offset pagination* (`PagedResponse`) untuk Master Data & Users, serta *Cursor-based pagination* (`CursorPagedResponse`) untuk aliran data operasional dan notifikasi, dilengkapi pencarian *debounced* (350 ms, minimal 3 karakter) dan validasi rentang tanggal (maks. 366 hari).
   - `ApiErrorParser` memetakan standar RFC 7807 `ProblemDetails` & `ValidationProblemDetails` ke dalam `sealed interface AppError`.
5. **Normalisasi Zona Waktu WIB (`DateTimeUtils.kt`)**
   - Menangani format tanggal `Z`, offset eksplisit, maupun `datetime2` SQL Server tanpa sufiks menjadi waktu **WIB (UTC+7)** berformat lokal `id-ID`.

---

## Tech Stack

| Kategori | Teknologi / Library | Versi |
| :--- | :--- | :--- |
| **Bahasa** | Kotlin | `2.2.10` |
| **UI Framework** | Jetpack Compose (BOM) & Material 3 | `2026.02.01` |
| **Navigasi** | Jetpack Navigation 3 (`runtime`, `ui`, `lifecycle-viewmodel`) | `1.0.1` / `2.10.0` |
| **Dependency Injection** | Dagger Hilt + KSP | `2.59.2` / `2.2.10-2.0.2` |
| **Networking** | Retrofit + OkHttp + Logging Interceptor | `2.11.0` / `4.12.0` |
| **JSON Serialization** | Kotlinx Serialization JSON | `1.8.0` |
| **Concurrency** | Kotlin Coroutines | `1.10.1` |
| **Local Storage** | Jetpack DataStore Preferences | `1.1.3` |
| **Image Loading** | Coil Compose | `2.7.0` |
| **Build & Desugaring** | Android Gradle Plugin / `desugar_jdk_libs` | `9.5.3` / `2.1.4` |
| **Testing** | JUnit 4, OkHttp MockWebServer, Coroutines Test, Compose UI Test | `4.13.2` / `4.12.0` / `1.10.1` |

---

## Struktur Proyek

```text
app/src/main/java/com/example/myapplication/
├── app/
│   ├── navigation/         # AppNavKey (Navigation 3), AppNavigation, RolePermissions
│   ├── shell/              # AppShell (ModalNavigationDrawer, TopBar, Profile Dialog)
│   ├── AppSessionViewModel.kt
│   ├── BreakDownMachineApplication.kt
│   └── MainActivity.kt
├── core/
│   ├── common/             # ApiResult/AppError, AppConstants, DateTimeUtils, ExportFileSaver, NetworkMonitor
│   ├── network/            # AuthInterceptor, TokenAuthenticator, DynamicBaseUrlInterceptor, ApiErrorParser, NetworkModule
│   ├── storage/            # SessionManager, SessionPreferences (DataStore), SessionModels
│   └── ui/
│       ├── components/     # Komponen UI reusable (AppDialog, KpiCard, StatusBadge, Dropdown, DatePicker, dll.)
│       └── theme/          # Color, Theme (ExtendedColors Light/Dark), Typography
└── feature/
    ├── auth/               # Login & Register (public department/line lookup)
    ├── dashboard/          # Dashboard analitik Canvas charts, Home carousel, Export .xlsx
    ├── masterdata/         # CRUD Unit Bisnis, Lini Produksi, Mesin & penempatan lini
    ├── notifications/      # List notifikasi cursor-paged, mark-as-read, deep-link
    ├── users/              # Manajemen akun pengguna, verifikasi SuperAdmin, CRUD Teknisi
    └── workflow/           # Pelaporan kerusakan, Penjadwalan, Approval & Form KYT, Log Perbaikan
```

---

## Pengujian (Testing)

Unit test tersedia di `app/src/test/java/com/example/myapplication/`:

- **`TokenAuthenticatorTest.kt`**: Menggunakan `MockWebServer` untuk memverifikasi *single-flight concurrent token refresh* (5 request paralel `401` hanya memicu 1 request refresh) serta pembersihan sesi saat *refresh token* kedaluwarsa.
- **`ApiContractAndJsonTest.kt`**: Memverifikasi deserialisasi kontrak JSON .NET (`AuthResponse`, `Dashboard`, `CursorPagedResponse` workflow, `NotificationResponse`) dan ekstraksi error `ProblemDetails` / `ValidationProblemDetails`.
- **`DateTimeAndRolePermissionsTest.kt`**: Menguji parsing berbagai format timestamp (`Z`, `+07:00`, SQL `datetime2`), konversi jadwal WIB ke UTC ISO, kebijakan otorisasi per peran, dan resolusi rute *deep-link* notifikasi.

Jalankan unit test melalui terminal atau Android Studio:

```bash
./gradlew testDebugUnitTest
```

---

## Cara Menjalankan Proyek

### Prasyarat

- **Android Studio** versi terbaru yang mendukung **AGP 9.5.3**, **Kotlin 2.2.10**, dan **Android SDK 37**.
- **JDK 11** atau lebih baru.
- Instance backend **.NET Web API** (*BreakDownMachine API*) yang sedang berjalan.

### Langkah Setup

1. **Clone repositori ini**:
   ```bash
   git clone https://github.com/<username>/<nama-repositori>.git
   cd MyApplication
   ```
2. **Buka di Android Studio** dan tunggu proses Gradle Sync selesai.
3. **Konfigurasi koneksi ke Backend API** (default: `http://127.0.0.1:5127/`):
   - **Menggunakan perangkat fisik / emulator via USB (`adb reverse`)**:
     ```bash
     adb reverse tcp:5127 tcp:5127
     ```
   - **Menggunakan Android Emulator standar**: Buka aplikasi → klik ikon **Pengaturan (⚙️)** di layar Login → pilih preset **`Emulator (10.0.2.2)`** (`http://10.0.2.2:5127/`).
   - **Menggunakan jaringan LAN lokal**: Masukkan IP LAN server melalui ikon **Pengaturan (⚙️)** di layar Login (contoh: `http://192.168.x.x:5127/`).
4. **Jalankan aplikasi** pada emulator atau perangkat Android (`minSdk 24`).