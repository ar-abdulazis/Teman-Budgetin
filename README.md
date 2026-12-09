# Teman Budgetin

**Teman Budgetin** adalah aplikasi pengelola keuangan pribadi dan keluarga **Android native** berbahasa Indonesia dengan antarmuka **fintech modern** (mode terang dan gelap, responsif untuk ponsel maupun tablet). Aplikasi ini berjalan secara **offline-first** menggunakan database lokal Room/SQLite dan mendukung sinkronisasi cloud opsional serta berbagi catatan keluarga secara selektif melalui Firebase.

> **Catatan Struktur Proyek:** Proyek ini adalah aplikasi **Android native (Kotlin & Jetpack Compose)** dengan `applicationId` `com.aistudio.temanbudgetin.kprwmx`. Folder `public/` menyimpan dokumen spesifikasi awal (*PRD*), sedangkan `docs/` berisi halaman statis (`docs/index.html`).

---

## Daftar Isi

1. [Fitur yang Tersedia](#1-fitur-yang-tersedia)
2. [Screenshot Aplikasi](#2-screenshot-aplikasi)
3. [Teknologi dan Versi Proyek](#3-teknologi-dan-versi-proyek)
4. [Persyaratan Perangkat dan Android Minimum](#4-persyaratan-perangkat-dan-android-minimum)
5. [Cara Mengunduh atau Mengambil Kode dari GitHub](#5-cara-mengunduh-atau-mengambil-kode-dari-github)
6. [Cara Membuka dan Menjalankan Proyek di Android Studio](#6-cara-membuka-dan-menjalankan-proyek-di-android-studio)
7. [Cara Membuat APK Debug (untuk Pengujian)](#7-cara-membuat-apk-debug-untuk-pengujian)
8. [Cara Membuat APK Release Bertanda Tangan](#8-cara-membuat-apk-release-bertanda-tangan)
9. [Cara Memasang APK di Ponsel Android](#9-cara-memasang-apk-di-ponsel-android)
10. [Panduan Penggunaan Singkat](#10-panduan-penggunaan-singkat)
11. [Cara Kerja Penyimpanan Offline dan Sinkronisasi Online](#11-cara-kerja-penyimpanan-offline-dan-sinkronisasi-online)
12. [Backup dan Pemulihan Data](#12-backup-dan-pemulihan-data)
13. [Batasan yang Diketahui & Konfigurasi yang Perlu Dilengkapi](#13-batasan-yang-diketahui--konfigurasi-yang-perlu-dilengkapi)
14. [Lisensi](#14-lisensi)

---

## 1. Fitur yang Tersedia

1. **Dasbor Fintech Ringkas (`DasborScreen`)**
   - Kartu **Total Saldo Dompet** aktif dan ringkasan arus kas periode berjalan.
   - Carousel kartu dompet yang dapat digeser secara horizontal.
   - Grafik tren interaktif yang dapat dialihkan antara **Pemasukan**, **Pengeluaran**, dan **Saldo**, lengkap dengan pemilih titik periode dan tabel angka.
   - Grafik batang komparatif **Anggaran vs Pengeluaran** per kategori beserta peringatan jika ada anggaran `>= 80%`.
   - Ringkasan tindak lanjut cepat (utang aktif, target dana, daftar belanja, dan transaksi terbaru) serta tautan ke halaman Laporan.
   - Filter periode **Mingguan**, **Bulanan**, **Tahunan**, dan **Rentang Khusus**.
   - Lencana ringkas **`D`** (Mode Demo) dan **`S`** (Status Sinkronisasi) di header yang mengarah ke **Mode & Sinkronisasi**.

2. **Dompet, Saldo & Transfer Internal (`DompetScreen`)**
   - Tiga dompet bawaan (**Tunai**, **Rekening Keluarga**, **Dompet Digital**) dan **Dompet Khusus** buatan pengguna.
   - Setiap dompet menyimpan nama, jenis, saldo awal, tanggal saldo awal, pemilik/anggota opsional, catatan penggunaan, dan status aktif/diarsipkan.
   - Mengarsipkan dompet tidak menghapus histori transaksi di dalamnya.
   - **Transfer antar dompet**: mengurangi saldo dompet sumber dan menambah saldo dompet tujuan tanpa memengaruhi total pemasukan, pengeluaran, atau laporan arus kas.
   - **Penanganan data lama (`Belum dialokasikan`)**: transaksi dari versi database sebelum fitur dompet tidak dipindahkan secara otomatis, ditandai `Belum dialokasikan`, tetap dihitung dalam laporan total, dan dapat dialokasikan secara manual (satuan maupun massal) melalui antarmuka peninjauan tanpa mengubah nominal, tanggal, kategori, catatan, atau ID transaksi.

3. **Transaksi, Kategori, Pencarian & Reset Periode (`TransaksiScreen`, `AddTransactionScreen`, `KategoriScreen`)**
   - Pencatatan pemasukan dan pengeluaran dengan pemilihan dompet aktif, kategori, tanggal, catatan, dan status transaksi berulang.
   - Pencarian berdasarkan nama/judul/kategori/catatan dan filter jenis serta rentang tanggal.
   - Pengelolaan kategori pemasukan & pengeluaran (tambah, ubah, arsipkan), termasuk kategori **Penerimaan pinjaman** (dipisahkan dari pendapatan biasa dan dapat ditautkan ke catatan utang) dan **Pemberian**.
   - Transaksi berulang berbasis persetujuan manual saat jatuh tempo.
   - Reset transaksi per hari, minggu, bulan, tahun, atau seluruh transaksi dengan pratinjau jumlah/nominal serta pembatalan (*undo*) dari banner dan log reset.

4. **Anggaran & Analisis Berbasis Aturan (`AnggaranScreen`, `AnalisisScreen`)**
   - Batas anggaran pengeluaran bulanan per kategori beserta rasio pemakaian.
   - Ringkasan analisis berbasis aturan yang memisahkan informasi **Tercatat**, **Estimasi**, dan **Saran** dengan tautan ke transaksi sumber.

5. **Utang/Piutang, Tujuan Dana, Daftar Belanja & Aset (`UtangScreen`, `TujuanScreen`, `BelanjaScreen`, `AsetScreen`)**
   - Pencatatan utang/piutang dengan prioritas (*Prioritas*, *Sedang*, *Santai*), pengurutan nominal terbesar/terkecil, catatan pembayaran cicilan, dan saran urutan pembayaran terpisah.
   - Target dana (*Goals*) dengan riwayat kontribusi.
   - Daftar belanja (harian, mingguan, bulanan) yang dapat dikonversi menjadi transaksi pengeluaran.
   - Pencatatan inventaris/aset keluarga lokal (tidak dibagikan otomatis).

6. **Laporan & Ekspor Data (`LaporanScreen`)**
   - Grafik donat komposisi pengeluaran per kategori dan tabel laporan periode mingguan, bulanan, tahunan, maupun rentang khusus.
   - Ekspor **CSV** dan **PDF** tersedia untuk seluruh pengguna melalui Storage Access Framework / berbagi berkas.
   - Ekspor **Excel (`.xlsx`)** sebagai pilihan terpisah.
   - Integrasi **Google Sheets** opt-in (hanya aktif setelah pengguna menyambungkan akun Google dan menyetujui izin `spreadsheets` & `drive.file`).

7. **Autentikasi, Profil, Mode & Sinkronisasi, serta Ruang Keluarga (`AuthScreen`, `ProfilScreen`, `ModeSinkronisasiScreen`, `KeluargaScreen`)**
   - Opsi akses awal: **Gunakan aplikasi offline tanpa akun**, **Lanjutkan dengan Google** (Jetpack Credential Manager), dan **Masuk lewat tautan email** (*Email Link*).
   - Halaman **Mode & Sinkronisasi** (`Lainnya → Mode & Sinkronisasi`): penjelasan arti Mode Demo (`D`), Mode Offline Lokal, dan Mode Cloud (`S`); waktu sinkronisasi terakhir; rincian item menunggu/gagal/konflik; tombol coba sinkronkan ulang; dialog resolusi konflik; serta penghapusan catatan aktif setelah konfirmasi.
   - Halaman **Profil**: ubah nama tampilan, foto profil lokal (*Android Photo Picker* tanpa izin penyimpanan luas), mata uang tampilan (`IDR`, `USD`, `SGD`, `MYR`), tema (*Ikuti Perangkat*, *Terang*, *Gelap*), pengingat, ekspor/impor cadangan JSON, dan penghapusan akun/data.
   - **Ruang Keluarga Selektif**: undangan via email Google yang harus disetujui penerima terlebih dahulu dan dapat dicabut kapan saja; utang, aset, dan transaksi pribadi tidak pernah dibagikan otomatis.

---

## 2. Screenshot Aplikasi

Screenshot antarmuka aplikasi **belum tersedia** di dalam repositori ini, sehingga belum ada pratinjau gambar yang ditautkan. Apabila ingin menambahkan screenshot untuk halaman GitHub, simpan gambar ke folder terpisah (misalnya `docs/screenshots/`) lalu tautkan secara relatif dari file ini.

---

## 3. Teknologi dan Versi Proyek

Seluruh teknologi dan versi berikut terdeteksi langsung dari `gradle/libs.versions.toml`, `app/build.gradle.kts`, dan `gradle/wrapper/gradle-wrapper.properties`:

- **Bahasa & UI:** Kotlin `2.4.21`, Jetpack Compose BOM `2024.09.00`, Material Design 3, Navigation Compose `2.8.9`, Activity Compose `1.10.1`, Lifecycle & ViewModel Compose `2.8.7`, Core KTX `1.18.0`, Kotlin Coroutines `1.10.2`.
- **Database & Penyimpanan Lokal:** Android Room `2.7.0` (`room-runtime`, `room-ktx`, `room-compiler` via KSP `2.3.14`), `TemanBudgetinDatabase` versi **5** dengan migrasi non-destruktif `MIGRATION_2_3`, `MIGRATION_3_4`, dan `MIGRATION_4_5`, serta `SharedPreferences` (`teman_budgetin_prefs`) untuk preferensi non-sensitif.
- **Cloud & Autentikasi Opsional:** Firebase BoM `35.1.0` (`firebase-auth`, `firebase-firestore`), Jetpack Credential Manager `1.5.0`, Google Identity (`googleid` `1.1.1`), Google Play Services Auth `21.3.0`.
- **Build & Konfigurasi Gradle:** Android Gradle Plugin `9.1.1`, Gradle Wrapper `9.3.1`, Google Services Plugin `4.5.0`, Secrets Gradle Plugin `2.0.1`, Java compatibility `VERSION_11`.
- **Pengujian:** JUnit `4.13.2`, Robolectric `4.16.1`, Compose UI Test, AndroidX Test (`core 1.6.1`, `junit 1.3.0`, `runner 1.6.2`), dan `firestore.test.js` untuk pengujian aturan Firestore.

---

## 4. Persyaratan Perangkat dan Android Minimum

Berdasarkan konfigurasi `app/build.gradle.kts` dan `app/src/main/AndroidManifest.xml`:

- **Versi Android Minimum (`minSdk`):** Android 7.0 Nougat (**API 24**)
- **Target & Compile SDK:** Android **API 36** (`compileSdk` 36.1, `targetSdk` 36)
- **Izin Manifest:** `android.permission.INTERNET` dan `android.permission.ACCESS_NETWORK_STATE` (pemilihan gambar menggunakan Android Photo Picker tanpa izin akses seluruh media).
- **Kebutuhan RAM / ruang penyimpanan minimum:** *belum dikonfigurasi / belum diukur secara resmi.*

---

## 5. Cara Mengunduh atau Mengambil Kode dari GitHub

> **Status Repositori Saat Ini:** Ruang kerja proyek ini **belum terhubung ke repositori Git atau remote GitHub** (`.git` belum diinisialisasi).

### Opsi A — Mengambil Kode dari Proyek AI Studio (Sebelum Diunggah ke GitHub)
1. Buka menu **Pengaturan (*Settings*)** di Google AI Studio pada proyek ini.
2. Pilih opsi **Export as ZIP** (atau *Download ZIP*) untuk mengunduh seluruh proyek ke komputer Anda.
3. Ekstrak file ZIP ke folder kerja lokal.
4. Sebelum mengunggah ke GitHub, periksa agar file rahasia, keystore, database lokal, maupun folder `build/` tidak ikut terunggah (`.gitignore` sudah disiapkan untuk menyaring file-file tersebut).

### Opsi B — Mengambil Kode Setelah Diunggah ke GitHub
Setelah Anda mengunggah kode ke repositori GitHub Anda sendiri:
- **Clone dengan Git:**
  ```bash
  git clone <URL_REPOSITORI_GITHUB_ANDA>
  cd <NAMA_FOLDER_REPOSITORI>
  ```
- **Atau unduh ZIP langsung dari GitHub:** buka halaman repositori → tombol **Code** → **Download ZIP**, lalu ekstrak berkasnya.

---

## 6. Cara Membuka dan Menjalankan Proyek di Android Studio

1. Pastikan Anda memakai **Android Studio** versi terbaru yang mendukung **Android Gradle Plugin 9.1.1**, **Android SDK Platform 36**, dan **JDK 11+**.
2. Buka Android Studio → pilih **Open** → arahkan ke folder root proyek (yang berisi `settings.gradle.kts`).
3. Tunggu hingga proses **Gradle Sync** selesai.
4. **Konfigurasi opsional Firebase & Secrets:**
   - Untuk menguji autentikasi Google/Email dan Cloud Firestore di proyek Firebase Anda sendiri, tempatkan berkas `app/google-services.json` dan sesuaikan `app/src/main/res/values/firebase_applet_config.xml` dengan ID database Firestore proyek Anda (ingat: jangan commit file kredensial ke repositori publik).
   - Catatan di `app/build.gradle.kts`: `missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN`, sehingga proyek tetap memperingatkan apabila `google-services.json` belum ada.
   - Jika suatu saat Anda memakai variabel lingkungan melalui Secrets Gradle Plugin, salin `.env.example` menjadi `.env` secara lokal (file `.env` sudah diabaikan oleh `.gitignore`).
5. Hubungkan ponsel Android (dengan *USB Debugging* aktif) atau buat **Android Emulator** melalui *Device Manager*.
6. Pilih konfigurasi run **app**, lalu klik tombol **Run** (`▶`).

---

## 7. Cara Membuat APK Debug (untuk Pengujian)

APK debug ditandatangani dengan konfigurasi `debugConfig` bawaan dan **hanya ditujukan untuk pengujian internal**, bukan untuk rilis ke publik atau Google Play Store.

1. Buka proyek di Android Studio dan pastikan Gradle Sync berhasil.
2. Dari menu atas pilih: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
3. *(Alternatif via terminal Android Studio)*:
   ```bash
   ./gradlew assembleDebug
   ```
4. Setelah build selesai, Android Studio menampilkan notifikasi dengan tautan **locate**. Lokasi berkas APK hasil build sesuai struktur proyek adalah:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```
5. Untuk menjalankan pengujian unit & Robolectric lokal sebelum membagikan APK debug:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

---

## 8. Cara Membuat APK Release Bertanda Tangan

APK release bertanda tangan **belum tersedia / belum dibuat** di repositori ini. Pemilik aplikasi harus membuatnya sendiri dengan kunci penandatanganan (*keystore*) pribadi.

1. Di Android Studio, pilih menu **Build → Generate Signed Bundle / APK...**
2. Pilih **APK** (atau **Android App Bundle** jika untuk Play Store), lalu klik **Next**.
3. Pada bagian **Key store path**, klik **Create new...** jika belum memiliki keystore (atau pilih keystore `.jks` yang sudah ada).
   - Simpan file keystore, *keystore password*, *key alias*, dan *key password* di tempat yang aman dan terpisah dari repositori kode.
   - Catatan konfigurasi di `app/build.gradle.kts`: blok `signingConfigs.release` membaca `KEYSTORE_PATH` (bawaan `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD`, dan `keyAlias = "upload"`.
4. Pilih build variant **`release`**, lalu klik **Create / Finish**.
5. Lokasi standar hasil APK release di Android Studio berada di `app/build/outputs/apk/release/` (atau lokasi tujuan yang Anda pilih pada wizard).

> **Peringatan Keamanan:** **Jangan pernah memasukkan file keystore (`.jks`/`.keystore`), password, maupun `keystore.properties` ke GitHub**, dan jangan menaruh berkas APK hasil build ke dalam branch kode biasa. Jika ingin membagikan APK release yang sudah ditandatangani kepada penguji, unggah berkas tersebut ke menu **GitHub Releases**.

---

## 9. Cara Memasang APK di Ponsel Android

1. Pindahkan berkas `app-debug.apk` (untuk uji coba) atau APK release bertanda tangan ke ponsel Android Anda (via kabel USB, Google Drive, atau mengunduh dari halaman *GitHub Releases*).
2. Buka aplikasi pengelola berkas (*Files* / *File Manager*) di ponsel dan ketuk berkas `.apk` tersebut.
3. Jika Android menampilkan permintaan izin **Instal aplikasi yang tidak dikenal** (*Install unknown apps*), buka **Setelan** dan aktifkan izin untuk aplikasi pengelola berkas atau browser yang digunakan.
4. Kembali ke dialog pemasangan dan ketuk **Instal** (*Install*).
5. **Catatan Peringatan Android:** Android dan Google Play Protect dapat menampilkan peringatan keamanan saat memasang APK di luar Google Play Store (terutama untuk APK debug). Pastikan Anda hanya memasang APK yang di-build langsung dari kode sumber proyek Anda sendiri.

---

## 10. Panduan Penggunaan Singkat

1. **Layar Awal (`AuthScreen`):** Pilih **Gunakan aplikasi offline tanpa akun** untuk langsung mencatat secara lokal, atau masuk dengan **Lanjutkan dengan Google** / **Masuk lewat tautan email** untuk mengaktifkan sinkronisasi Cloud Firestore.
2. **Dasbor:** Pantau total saldo dompet aktif, geser kartu dompet untuk melihat detail atau mutasi per dompet, gunakan filter **Mingguan / Bulanan / Tahunan / Rentang Khusus**, ubah tampilan grafik tren (**Pemasukan / Pengeluaran / Saldo**), dan pantau grafik batang **Anggaran vs Pengeluaran**.
   - Ketuk ikon/huruf **`D`** untuk melihat/mengubah Mode Demo atau **`S`** untuk memeriksa status sinkronisasi.
3. **Dompet & Transfer:** Buka lewat kartu **Dompet** di Dasbor atau **`Lainnya → Dompet, Saldo & Transfer`** untuk membuat dompet baru, mengubah saldo awal/catatan, mengarsipkan dompet tanpa kehilangan riwayat, mencatat transfer antar dompet, atau mengalokasikan transaksi lama yang masih berstatus `Belum dialokasikan`.
4. **Transaksi & Kategori:** Gunakan tombol **Tambah Pemasukan/Pengeluaran** untuk mencatat transaksi dengan memilih dompet asal/tujuan, atau buka tab **Transaksi** untuk mencari, memfilter rentang tanggal, mengelola kategori, dan melakukan reset periode.
5. **Anggaran, Tujuan & Menu Lainnya:** Atur batas anggaran di tab **Anggaran**, pantau tabungan target di tab **Tujuan**, dan akses **Utang & Cicilan**, **Daftar Belanja**, **Analisis**, **Laporan & Ekspor**, **Ruang Keluarga**, **Aset**, **Profil**, serta **Mode & Sinkronisasi** di tab **Lainnya**.

---

## 11. Cara Kerja Penyimpanan Offline dan Sinkronisasi Online

Implementasi penyimpanan di aplikasi bekerja dalam tiga kondisi:

1. **Mode Demo (`D`)**: Menampilkan data contoh terpisah untuk simulasi/peninjauan tampilan. Perubahan pada Mode Demo tidak memengaruhi database data nyata Anda dan tidak pernah diunggah ke cloud.
2. **Mode Offline Lokal (Tanpa Akun):** Seluruh catatan disimpan secara lokal di database Room/SQLite perangkat (`teman_budgetin_local.db`) dengan preferensi non-sensitif di `SharedPreferences` (`teman_budgetin_prefs`). Tidak ada pengiriman data ke cloud.
3. **Mode Akun Cloud (`S`) — Memerlukan Konfigurasi Firebase Aktif:**
   - Aplikasi tetap menyimpan salinan lokal di Room SQLite (offline-first) dan menyinkronkan koleksi berikut ke Cloud Firestore berdasarkan UID pengguna (atau keanggotaan yang diterima di Ruang Keluarga) apabila perangkat online dan konfigurasi Firebase valid tersedia:
     - `transactions`, `budgets`, `debts`, `debt_payments`, `goals`, `goal_contributions`, `shopping_items`, serta `families` dan `family_invitations`.
   - Data berikut saat ini **tetap disimpan lokal di Room SQLite perangkat dan belum disinkronkan ke Firestore**:
     - `wallets`, `wallet_transfers`, `categories`, `assets`, `reset_logs`, `sync_metadata`, dan `local_account_profile`.
   - Pusat **Mode & Sinkronisasi** memisahkan status *Tersinkron*, *Menunggu*, *Gagal*, *Di Perangkat*, *Belum Pasti*, dan *Konflik*. Aplikasi tidak menandai status sebagai **Tersinkron** jika masih ada antrean/kegagalan/konflik atau verifikasi sinkronisasi belum berhasil.
   - Akun **Username + Password**: Validasi form lokal sudah ada, namun login/daftar berbasis username **belum dikonfigurasi** untuk autentikasi cloud karena backend penerbit *Firebase Custom Token* belum tersedia (`UsernameAuthPolicy.IS_USERNAME_BACKEND_CONFIGURED = false`).

---

## 12. Backup dan Pemulihan Data

Fungsi cadangan dan pemulihan tersedia melalui **`Lainnya → Profil → Cadangkan & Pulihkan`** (`BackupManager.kt`, skema `CURRENT_SCHEMA_VERSION = 1`):

- **Ekspor Cadangan JSON:** Menghasilkan file JSON berisi `categories`, `transactions`, `budgets`, `debts`, `debtPayments`, `goals`, `goalContributions`, `shoppingItems`, `assets`, `resetLogs`, serta preferensi tampilan non-sensitif (`displayName`, `currencyCode`, `themePreference`, `notificationsEnabled`). **Password, token auth, dan kredensial tidak pernah disertakan.**
- **Pemulihan Cadangan JSON:** Pilih file cadangan `.json` untuk melihat pratinjau jumlah catatan sebelum memulihkan, lalu pilih **Gabungkan** (*merge*) atau **Ganti Semua**. Sebelum menimpa data, aplikasi otomatis menyimpan salinan cadangan keamanan di penyimpanan internal perangkat (`files/safety_backups/`).
- **Catatan Batasan Backup:** Tabel `wallets` dan `wallet_transfers` (fitur Room versi 5) **belum termasuk** dalam payload cadangan JSON v1; data dompet dan transfer saat ini tersimpan di database Room perangkat.

---

## 13. Batasan yang Diketahui & Konfigurasi yang Perlu Dilengkapi

- **Autentikasi Username + Password belum dikonfigurasi:** memerlukan backend *Firebase Custom Token* eksternal (`IS_USERNAME_BACKEND_CONFIGURED = false`). Saat ini gunakan Mode Offline Lokal, Google Sign-In, atau Email Link.
- **Cakupan Sinkronisasi Cloud & Backup JSON:** Dompet (`wallets`), transfer antar dompet (`wallet_transfers`), kategori kustom, dan aset saat ini hanya tersimpan lokal di Room SQLite perangkat dan belum disinkronkan ke Cloud Firestore; `wallets` & `wallet_transfers` juga belum masuk dalam skema ekspor/impor JSON v1.
- **Konfigurasi Firebase & OAuth mandiri:** Jika membangun ulang dari repositori GitHub di luar lingkungan asli proyek, pemilik aplikasi harus menyediakan berkas konfigurasi proyek Firebase sendiri (`app/google-services.json`, `firebase_applet_config.xml`) dan memastikan OAuth Client ID Google Sheets/Drive terkonfigurasi pada proyek GCP yang sesuai.
- **Screenshot aplikasi:** belum tersedia di repositori.
- **Repositori GitHub & Keystore Release:** belum terhubung/belum dibuat di proyek ini; pemilik perlu menyiapkan repositori GitHub dan keystore release pribadi sebelum merilis APK.

---

## 14. Lisensi

Lisensi proyek **belum ditentukan** dan repositori belum menyertakan berkas `LICENSE`. Apabila kode sumber akan dipublikasikan ke GitHub, tambahkan berkas `LICENSE` yang sesuai dengan kebutuhan pemilik repositori.
