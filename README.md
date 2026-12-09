# Teman Budgetin

**Teman Budgetin** adalah aplikasi pencatatan keuangan pribadi dan keluarga **Android native** berbahasa Indonesia dengan nuansa buku kas retro-vintage modern. Aplikasi ini dirancang dengan pendekatan **offline-first** menggunakan penyimpanan lokal di perangkat serta mendukung sinkronisasi cloud opsional dan ruang berbagi keluarga selektif melalui Firebase.

> **Catatan Jenis Proyek:** Repositori ini berisi proyek **Android native (Kotlin & Jetpack Compose)**, bukan aplikasi web. Folder `public/` hanya menyimpan dokumen spesifikasi awal (*PRD*), sedangkan folder `docs/` berisi halaman informasi statis untuk GitHub Pages.

---

## Fitur yang Sudah Berfungsi Saat Ini

1. **Dasbor & Ringkasan Kas**
   - Ringkasan saldo, pemasukan, pengeluaran, grafik donat rincian pengeluaran per kategori, dan grafik tren garis pemasukan vs pengeluaran.
   - Mode Demo terpisah untuk mencoba alur aplikasi tanpa mencampur data asli pengguna.

2. **Transaksi, Kategori, Pencarian, & Reset Periode**
   - Pencatatan transaksi pemasukan dan pengeluaran lengkap dengan pencarian (nama kategori, catatan, akun), filter jenis, dan filter rentang tanggal (hari ini, minggu, bulan, tahun, dan rentang khusus).
   - Pengelolaan kategori pemasukan dan pengeluaran (tambah, ubah, arsipkan, dan aktifkan kembali), termasuk pemisahan kategori **"Penerimaan pinjaman"** sebagai dana non-pendapatan yang dapat ditautkan ke catatan utang.
   - Transaksi berulang berbasis persetujuan manual saat jatuh tempo (tidak dicatat otomatis tanpa konfirmasi).
   - Reset transaksi berdasarkan hari, minggu, bulan, tahun, atau seluruh transaksi dengan pratinjau jumlah & nominal sebelum konfirmasi serta opsi pembatalan (*undo*) dari banner maupun Log Reset.

3. **Anggaran & Analisis Berbasis Aturan**
   - Batas anggaran per kategori dengan indikator progres pemakaian.
   - Evaluasi keuangan berbasis aturan yang memisahkan label **Tercatat**, **Estimasi**, dan **Saran** secara netral serta dapat ditelusuri hingga ke transaksi sumbernya.

4. **Utang/Piutang, Tujuan Dana, Daftar Belanja, & Aset**
   - Pencatatan utang dan piutang dengan prioritas pilihan pengguna (*Prioritas*, *Sedang*, *Santai*), pengurutan nominal terbesar/terkecil, pencatatan cicilan/pembayaran, serta panel rekomendasi urutan pembayaran terpisah sebagai saran netral (bukan nasihat keuangan profesional).
   - Target dana (*Goals*) dan riwayat kontribusi.
   - Daftar belanja (harian, mingguan, bulanan) dengan konversi item belanja ke transaksi.
   - Pencatatan aset keluarga lokal (tetap tersimpan di perangkat dan tidak dibagikan otomatis).

5. **Laporan & Ekspor Data**
   - Laporan periode mingguan, bulanan, tahunan, dan rentang tanggal khusus.
   - Ekspor dasar **CSV** dan **PDF** tersedia untuk seluruh pengguna melalui Storage Access Framework (SAF) dan berbagi berkas tanpa izin penyimpanan luas.
   - Ekspor **Excel (`.xlsx`)** sebagai fitur terpisah (sheet Ringkasan & Transaksi).
   - Integrasi **Google Sheets** sebagai fitur opt-in terpisah yang hanya aktif setelah pengguna menyambungkan akun Google dan menyetujui izin akses Sheets/Drive secara eksplisit.

6. **Autentikasi, Profil, Sinkronisasi, & Cadangan**
   - Pilihan awal: **Gunakan aplikasi offline tanpa akun** (Profil Lokal), **Lanjutkan dengan Google** (Credential Manager), atau **Masuk lewat tautan email** (*Email Link*).
   - Halaman Profil lengkap: ubah nama tampilan, pilih foto profil lokal (*Android Photo Picker*), pilihan mata uang tampilan (`IDR`, `USD`, `SGD`, `MYR`), tema (*Perangkat*, *Terang*, *Gelap*), pengaturan pengingat notifikasi, dan penghapusan akun/data.
   - Pusat sinkronisasi dengan pelacakan status (*sinkron*, *menunggu*, *gagal*, *konflik*), dialog resolusi konflik, dan opsi penggabungan data lokal saat masuk ke akun cloud.
   - Cadangan dan pemulihan lokal berbasis **JSON** (mode *Gabungkan* atau *Ganti Semua* dengan cadangan keamanan internal otomatis sebelum menimpa data).

7. **Ruang Keluarga Selektif (Cloud)**
   - Data keuangan pribadi diisolasi per UID pengguna dan dipisahkan dari ruang keluarga.
   - Undangan ke ruang keluarga dikirim berdasarkan email Google terverifikasi dan wajib diterima terlebih dahulu oleh penerima sebelum akses diberikan; pemilik dapat mencabut akses anggota atau undangan kapan saja.
   - Utang, aset, dan transaksi pribadi tidak pernah dibagikan secara otomatis.

---

## Teknologi yang Digunakan

- **Bahasa & UI:** Kotlin, Jetpack Compose (`composeBom 2024.09.00`), Material Design 3, Navigation Compose, ViewModel & Kotlin StateFlow, Kotlin Coroutines.
- **Database Lokal:** Android Room `2.7.0` (SQLite) dengan KSP dan skema migrasi (`MIGRATION_2_3`, `MIGRATION_3_4`), serta `SharedPreferences` untuk preferensi tampilan/aplikasi (tanpa menyimpan kata sandi).
- **Cloud & Autentikasi Opsional:** Firebase Authentication, Cloud Firestore (`firestore.rules` dengan isolasi per UID dan validasi keanggotaan ruang keluarga), Jetpack Credential Manager (`googleid`), serta Google Play Services Auth untuk integrasi Google Sheets/Drive opt-in.
- **Build & Pengujian:** Gradle Kotlin DSL (Android Gradle Plugin `9.1.1`, `minSdk 24`, `targetSdk 36`), JUnit 4, Robolectric `4.16.1`, Compose UI Test, dan pengujian aturan Firestore (`firestore.test.js`).

---

## Cara Mencoba atau Memasang Aplikasi

Karena repositori ini adalah **kode sumber Android native**, mengunduh atau meng-clone repositori GitHub **tidak langsung memasang aplikasi ke ponsel**. Aplikasi harus di-build menjadi berkas APK terlebih dahulu (atau diinstal dari berkas APK hasil build apabila tersedia pada halaman *Releases*).

### Prasyarat Build Lokal
- Android Studio (versi terbaru yang mendukung AGP `9.1.1`) atau Android SDK Platform 36 & Build Tools.
- JDK 11 atau lebih baru.

### Langkah Build & Jalankan

1. Clone repositori:
   ```bash
   git clone <URL_REPOSITORI_ANDA>
   cd <NAMA_FOLDER_PROYEK>
   ```
2. Siapkan konfigurasi Firebase proyek Anda sendiri di `app/google-services.json` apabila ingin menguji autentikasi dan sinkronisasi cloud (untuk mode offline lokal saja, build tetap memerlukan berkas konfigurasi proyek yang valid sesuai plugin Google Services).
3. Jika menambahkan kunci rahasia lokal opsional untuk Secrets Gradle Plugin, salin `.env.example` menjadi `.env` (jangan pernah meng-commit `.env`).
4. Build APK debug:
   ```bash
   ./gradlew assembleDebug
   ```
   Berkas APK hasil build berada di:
   `app/build/outputs/apk/debug/app-debug.apk`
5. Untuk menjalankan unit test & Robolectric test lokal:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
6. Pasang `app-debug.apk` ke perangkat Android atau emulator (atau jalankan langsung tombol **Run** dari Android Studio).

---

## Catatan Konfigurasi & Keamanan Repositori

- Aplikasi ini **tidak** menyimpan password atau hash password di SQLite/Room, Cloud Firestore, maupun `SharedPreferences`.
- File `local.properties`, `.env`, `debug.keystore`, dan direktori hasil build sudah masuk ke `.gitignore`.
- File `app/google-services.json`, `firebase-applet-config.json`, dan `debug.keystore.base64` saat ini **tidak** diabaikan oleh `.gitignore`. Sebelum mempublikasikan atau mendistribusikan repositori publik, pastikan berkas konfigurasi sensitif dan keystore dikelola sesuai kebijakan keamanan proyek Anda.

---

## Status Pengembangan

- **Siap Digunakan di Aplikasi:** Pencatatan transaksi, kategori, anggaran, analisis aturan, utang/piutang, tujuan dana, daftar belanja, aset lokal, ekspor laporan (CSV, PDF, Excel `.xlsx`, dan Google Sheets opt-in), cadangan/pemulihan JSON, profil offline, login Google, login tautan email, serta ruang keluarga selektif di Firestore.
- **Menunggu Infrastruktur Backend:** Alur antarmuka pendaftaran dan masuk menggunakan **Username + Password** sudah tersedia beserta validasi lokal, namun **belum aktif untuk autentikasi cloud** karena backend penerbit *Firebase Custom Token* belum dikonfigurasi dan di-deploy (`UsernameAuthPolicy.IS_USERNAME_BACKEND_CONFIGURED = false`).
- **Halaman Informasi Publik:** Tersedia versi statis di folder `docs/` (`docs/index.html`) untuk publikasi GitHub Pages.

---

## Lisensi

Repositori ini **belum menyertakan berkas `LICENSE`**. Hak cipta tetap melekat pada pemilik repositori sampai berkas lisensi resmi ditambahkan.
