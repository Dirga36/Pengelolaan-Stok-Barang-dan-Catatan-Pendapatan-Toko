# Kelola Toko

**Pengelolaan Stok Barang & Catatan Pendapatan Toko** adalah aplikasi desktop untuk membantu toko kecil mencatat persediaan dan transaksi secara konsisten. Aplikasi ini menghubungkan barang masuk, pesanan, konfirmasi pembayaran, dan laporan pendapatan sehingga stok maupun omzet lebih mudah dipantau.

**Versi:** 1.0.0

## Fitur

- Ringkasan omzet bulan berjalan, transaksi lunas, dan pesanan yang menunggu pembayaran.
- Pencatatan barang masuk dan pendaftaran barang baru beserta riwayat mutasi stok.
- Pembuatan pesanan multi-item dengan pengecekan stok.
- Konfirmasi atau pembatalan pembayaran; stok dan pendapatan diperbarui saat pesanan lunas.
- Laporan pendapatan bulanan dan riwayat mutasi stok.

## Pratinjau

| Ringkasan toko | Tambah stok |
| --- | --- |
| ![Ringkasan toko](docs/screenshots/beranda-ikhtisar.png) | ![Tambah stok](docs/screenshots/tambah-stok.png) |

| Catat pesanan | Konfirmasi pembayaran |
| --- | --- |
| ![Catat pesanan](docs/screenshots/catat-pesanan.png) | ![Konfirmasi pembayaran](docs/screenshots/konfirmasi-pembayaran.png) |

**Laporan pendapatan**

![Laporan pendapatan](docs/screenshots/laporan-pendapatan.png)

## Tech stack

- Java 25
- JavaFX 27.0.1.1 (Controls dan FXML)
- SQLite melalui Xerial SQLite JDBC 3.55.0.0
- Maven

## Instalasi untuk pengguna Windows

1. Buka [halaman Releases](https://github.com/Dirga36/Pengelolaan-Stok-Barang-dan-Catatan-Pendapatan-Toko/releases/latest) dan unduh `KelolaTokoSetup.exe`.
2. Jalankan installer dan ikuti petunjuknya.
3. Buka **Kelola Toko** dari shortcut Start Menu.

Installer menyertakan runtime Java yang dibutuhkan. Pengguna tidak perlu memasang Java, JDK, ataupun Maven.

Database disimpan di `%LOCALAPPDATA%\KelolaToko\database.db` (umumnya `C:\Users\<nama-pengguna>\AppData\Local\KelolaToko\database.db`). Aplikasi membuat direktori tersebut saat pertama kali tersambung ke database. Prioritas lokasi kustom adalah properti Java `app.database.path`, lalu variabel lingkungan `APP_DATABASE_PATH`, kemudian lokasi default tersebut. Jika `LOCALAPPDATA` tidak tersedia dan tidak ada override, aplikasi berhenti dengan pesan yang jelas.

Uninstall menghapus berkas aplikasi, tetapi **tidak menghapus database atau data toko** di `%LOCALAPPDATA%\KelolaToko`. Salin atau hapus folder data itu secara manual hanya jika memang ingin menghapus data. Jika memperbarui dari versi lama yang memakai `database.db` di direktori kerja aplikasi, tutup aplikasi dan salin database lama ke lokasi baru sebelum menjalankan versi baru.

## Menjalankan dari source

### Prasyarat pengembangan

- Windows
- JDK 25 (pastikan `java` dan `jpackage` tersedia di `PATH`)
- Maven 3.9 atau lebih baru

```powershell
git clone <URL-repositori> demo
cd demo
mvn clean javafx:run
```

`javafx:run` mengunduh dependensi melalui Maven, membangun aplikasi, lalu menjalankannya agar dapat diuji atau di-debug. Untuk debugging dari VS Code, buka folder hasil clone dan gunakan ekstensi Java.

### Database saat menjalankan dari source

SQLite membuat skema secara otomatis saat aplikasi pertama kali dijalankan. Untuk memilih lokasi selain `%LOCALAPPDATA%\KelolaToko\database.db`, atur variabel lingkungan sebelum menjalankan aplikasi:

```powershell
$env:APP_DATABASE_PATH = "C:\data\kelola-toko.db"
mvn clean javafx:run
```

Properti Java `-Dapp.database.path=<jalur>` dapat dipakai sebagai override dengan prioritas tertinggi.

## Build image aplikasi dan installer Windows

Pastikan JDK 25, Maven, dan berkas `icon.ico` tersedia. Dari direktori root proyek, buat image aplikasi beserta pemberitahuan dan teks lisensi:

```powershell
.\build-windows.ps1
```

Image hasil build berada di `dist\Kelola Toko`. Untuk membuat installer Inno Setup, pasang Inno Setup lalu jalankan:

```powershell
ISCC.exe script.iss
```

Installer dibuat sebagai `dist-installer\KelolaTokoSetup.exe`. Folder data pengguna tidak termasuk dalam aturan uninstall. `AppId` installer dipertahankan sebagai `DemoApp` agar instalasi versi berikutnya dikenali sebagai upgrade.

Build mengemas pemberitahuan dan teks lisensi dependensi di `dist\Kelola Toko\licenses`; installer menyertakannya bersama aplikasi. Rinciannya ada di [THIRD-PARTY-NOTICES.txt](THIRD-PARTY-NOTICES.txt). JavaFX 27.0.1.1 menggunakan GPL versi 2 dengan Classpath Exception; Xerial SQLite JDBC 3.55.0.0 menggunakan Apache License 2.0 dan menyertakan lisensi SQLite JDBC lama, sedangkan mesin SQLite sendiri berada di domain publik.

### Penandatanganan dan SmartScreen

Installer ini tidak ditandatangani dengan sertifikat penerbit. Untuk distribusi publik, tandatangani installer dan executable aplikasi bila sesuai menggunakan sertifikat Authenticode yang tepercaya, sertakan timestamp RFC 3161, dan lindungi kunci privat (idealnya di penyimpanan perangkat keras atau layanan penandatanganan). Penandatanganan membantu menunjukkan penerbit dan integritas berkas, tetapi tidak menjamin peringatan Microsoft Defender SmartScreen langsung hilang.

## Struktur proyek

```text
src/
├── main/
│   ├── java/       # Aplikasi, controller, model, repository, service, dan util
│   └── resources/  # FXML, stylesheet, ikon, dan migrasi skema SQLite
docs/
└── screenshots/    # Screenshot pratinjau README
```
