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

## Instalasi dan menjalankan

### Prasyarat

- Windows
- JDK 25 (pastikan `java` dan `jpackage` tersedia di `PATH`)
- Maven 3.9 atau lebih baru

### Clone dan jalankan untuk debug

```powershell
git clone <URL-repositori> demo
cd demo
mvn clean javafx:run
```

`javafx:run` mengunduh dependensi yang diperlukan melalui Maven, membangun aplikasi, lalu menjalankannya agar dapat diuji atau di-debug. Untuk debugging dari VS Code, buka folder hasil clone dan gunakan ekstensi Java; proyek ini menyediakan konfigurasi build Maven standar.

### Database

SQLite membuat skema secara otomatis saat aplikasi pertama kali dijalankan. Secara default, file database `database.db` dibuat di direktori kerja saat ini. Untuk memilih lokasi lain, atur variabel lingkungan `APP_DATABASE_PATH` sebelum menjalankan aplikasi:

```powershell
$env:APP_DATABASE_PATH = "C:\data\kelola-toko.db"
mvn clean javafx:run
```

### Build JAR dan aplikasi Windows

Dari direktori root proyek, jalankan perintah berikut di PowerShell:

```powershell
mvn clean package dependency:copy-dependencies "-DincludeScope=runtime" "-DoutputDirectory=target\jpackage"

Copy-Item target\demo-1.0.0.jar target\jpackage\

jpackage --type app-image --name Demo --dest dist `
  --module-path target\jpackage `
  --module com.aplikasi_pengelolaan_dan_pencatatan/com.aplikasi_pengelolaan_dan_pencatatan.App
```

Image aplikasi hasil build berada di `dist\Demo`. Distribusi ini ditujukan untuk Windows dan membutuhkan JDK 25 saat proses build.

## Struktur proyek

```text
src/
├── main/
│   ├── java/       # Aplikasi, controller, model, repository, service, dan util
│   └── resources/  # FXML, stylesheet, ikon, dan migrasi skema SQLite
docs/
└── screenshots/    # Screenshot pratinjau README
```
