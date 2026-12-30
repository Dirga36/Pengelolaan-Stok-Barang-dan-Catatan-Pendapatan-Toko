Kamu adalah Senior Software Engineer (JavaFX + Maven + SQLite). Implementasikan aplikasi desktop "Pengelolaan Stok Barang & Catatan Pendapatan Toko" di workspace ini berdasarkan rancangan PDF terlampir (`RancanganAplikasiStokdanPendapatan-1.2.pdf`) dan desain UI yang ada di Figma melalui Figma MCP server.

SUMBER DESAIN (FIGMA MCP):
- File / Frame Figma: https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=0-1&t=FQzgaFvNdFuFuV5w-1
  - Beranda / Ringkasan Toko: https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=3-2&t=FQzgaFvNdFuFuV5w-0
  - Tambah Stok Barang: https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=3-65&t=FQzgaFvNdFuFuV5w-0 dan https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=3-317&t=FQzgaFvNdFuFuV5w-0
  - Catat Pesanan Pelanggan: https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=3-128&t=FQzgaFvNdFuFuV5w-0
  - Konfirmasi Pembayaran: https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=3-191&t=FQzgaFvNdFuFuV5w-0 dan https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=3-380&t=FQzgaFvNdFuFuV5w-0
  - Laporan Pendapatan & Mutasi Stok: https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=3-254&t=FQzgaFvNdFuFuV5w-0 dan https://www.figma.com/design/O7htTfikJKsPDXgu92CKut/Pengelolaan-Stok-Barang---Catatan-Pendapatan-Toko?node-id=3-443&t=FQzgaFvNdFuFuV5w-0

LANGKAH KERJA WAJIB:
1. Inspeksi workspace terlebih dahulu (`pom.xml`, struktur package, konfigurasi koneksi SQLite, dan kode/FXML yang sudah ada). Jangan menimpa konfigurasi penting tanpa alasan.
2. Gunakan Figma MCP server untuk membaca layout, spacing, warna, tipografi, komponen, dan state tiap layar dari link/node ID di atas. Terjemahkan menjadi file CSS JavaFX (`styles.css`) dan view/FXML yang konsisten.
3. Susun rencana singkat perubahan (skema DB, model/DAO/service, controller/FXML/CSS) sebelum mulai menulis kode.

TECH STACK & ARSITEKTUR:
- Stack proyek saat ini: Java (JDK), JavaFX, Maven, dan SQLite (database `inventory_management_system`).
- Pisahkan kode dengan rapi: `model`, `dao`/`repository`, `service`, `controller`, dan `resources` (FXML + CSS).
- Gunakan JDBC `PreparedStatement` untuk semua query dan koneksi yang dapat dikonfigurasi dengan mudah (hindari hardcoded kredensial tersebar di banyak file).

ALUR FUNGSIONAL & ATURAN BISNIS (WAJIB DARI PDF):
1. Tambah Stok Barang (Barang Masuk)
   - Input nama/kode barang dan jumlah masuk.
   - Validasi: jumlah harus > 0 (jika <= 0 atau bukan angka, tampilkan pesan perbaikan inline).
   - Jika barang sudah terdaftar: tambahkan jumlah baru ke stok lama.
   - Jika barang belum terdaftar: tampilkan/aktifkan form pendaftaran barang baru (nama barang, harga jual, stok awal).
   - Simpan riwayat barang masuk otomatis beserta tanggal dan jumlah.

2. Catat Pesanan Pelanggan (Buat Pesanan)
   - Mendukung pembelian multi-item dalam satu pesanan.
   - Cek sisa stok saat barang dipilih/ditambahkan. Jika jumlah melebihi stok, tampilkan peringatan sisa stok dan tolak penambahan agar tidak salah jual.
   - Hitung total tagihan secara otomatis.
   - Simpan pesanan dengan status `MENUNGGU_PEMBAYARAN`. Pada tahap ini stok BELUM dipotong dan uang BELUM masuk pendapatan bulanan.

3. Konfirmasi Pembayaran (Inti Otomatisasi)
   - Sediakan filter status: Semua, Menunggu Pembayaran, Lunas, Dibatalkan.
   - Tombol "Konfirmasi Pembayaran" hanya dijalankan setelah uang diterima.
   - Gunakan transaksi database SQLite atomik (`setAutoCommit(false)` -> `commit()` / `rollback()`):
     a. Pastikan status pesanan saat ini bukan `LUNAS` (gunakan conditional update atau row locking `SELECT ... FOR UPDATE` untuk mencegah klik ganda / konfirmasi ulang).
     b. Cek ulang sisa stok seluruh item pesanan masih mencukupi. Jika tidak cukup, batalkan transaksi dan tampilkan pesan error.
     c. Jika valid: ubah status menjadi `LUNAS`, kurangi stok tiap barang sesuai jumlah, catat riwayat barang keluar (mutasi stok), dan simpan timestamp pembayaran.
   - Jika pembayaran gagal/dibatalkan: ubah status ke `BATAL`, stok tetap utuh, dan tidak masuk laporan kas.
   - Di UI, untuk pesanan yang sudah `LUNAS`, nonaktifkan/sembunyikan tombol konfirmasi dan tampilkan badge "Sudah Lunas".

4. Laporan Pendapatan Bulanan & Pemeriksaan Gudang
   - Filter berdasarkan Bulan dan Tahun.
   - Tampilkan Total Uang Masuk (Omzet dalam format Rupiah) dan Jumlah Transaksi berstatus `LUNAS` pada periode tersebut.
   - Pastikan transaksi `MENUNGGU_PEMBAYARAN` dan `BATAL` TIDAK pernah masuk ke hitungan omzet.
   - Sediakan tampilan/tab "Riwayat Mutasi Stok" (tanggal, barang, jenis MASUK/KELUAR, jumlah, keterangan/ID pesanan) untuk pemeriksaan gudang.

4 PENGAMAN OTOMATIS YANG HARUS TERBUKTI DI KODE & UI:
- Barang hampir habis / stok kurang -> pesanan dan konfirmasi ditolak jika jumlah > sisa stok (stok tidak pernah minus).
- Tombol ditekan dua kali -> pesanan `LUNAS` tidak bisa dikonfirmasi ulang (aman di UI dan di transaksi DB).
- Pembeli menunda atau batal bayar -> hanya transaksi `LUNAS` yang dihitung sebagai pendapatan bulanan.
- Pemeriksaan gudang -> setiap barang masuk dan keluar tercatat di tabel riwayat mutasi stok.

VERIFIKASI AKHIR:
- Pastikan seluruh label, pesan validasi, dan format mata uang (`Rp ...`) menggunakan Bahasa Indonesia.
- Jalankan build Maven (`mvn clean compile` / `mvn package` sesuai setup proyek) untuk memastikan tidak ada error kompilasi.
- Berikan ringkasan file yang dibuat/diubah serta instruksi menjalankan migrasi SQL dan aplikasi.