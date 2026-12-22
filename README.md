# Gym Barcelona — JavaFX (versi pembenaran)

Proyek dasar JavaFX berdasarkan ERD, class diagram, dan 10 rancangan UI yang dikirim. ZIP sumber yang tersedia berisi gambar UI, bukan source code Java yang sudah ada, sehingga proyek ini merupakan implementasi dasar baru yang mengikuti rancangan tersebut.

## Pembetulan yang diterapkan

1. `pembayaran.id_keanggotaan` dibuat **nullable**. Pembayaran bulanan menyimpan ID keanggotaan, sedangkan pembayaran pengunjung harian menggunakan `NULL`.
2. Tabel dan record `kunjungan` ditambahkan. Ini diperlukan agar angka **Kunjungan hari ini** menghitung check-in anggota bulanan maupun pengunjung harian, bukan hanya jumlah transaksi.
3. Registrasi anggota dan pembayaran pertama dijalankan dalam satu transaksi database.
4. Perpanjangan anggota dan pencatatan pembayaran perpanjangan dijalankan dalam satu transaksi database.
5. Pembayaran harian dan pencatatan kunjungan hariannya dijalankan dalam satu transaksi database.
6. Tarif harus tepat salah satu: harian atau bulanan. Ketika tarif baru dibuat untuk jenis dan kategori yang sama, tarif aktif sebelumnya otomatis dinonaktifkan.
7. Nominal uang disimpan sebagai `DECIMAL(15,2)` / `BigDecimal`, bukan `DOUBLE`.
8. Password disimpan sebagai hash BCrypt. Kode ID seperti `AG-00001` (5 digit) serta `TR-0001`, `PY-0001`, dan `USR-0001` (4 digit) dibentuk untuk tampilan dari primary key integer.

## Teknologi

- Java 21
- JavaFX Controls 21
- SQLite
- JDBC
- BCrypt
- Maven

## Menjalankan aplikasi

**Dari VS Code (tanpa Maven di terminal):** buka `src/main/java/com/gymbarcelona/Launcher.java`, lalu klik **Run**. Jalankan `Launcher`, bukan `MainApp`, supaya tidak muncul error *JavaFX runtime components are missing*.

**Dari terminal (butuh Java 21 dan Maven):**

```bash
mvn clean javafx:run
```

Database `gym-barcelona.db` akan dibuat otomatis pada folder kerja aplikasi saat pertama dijalankan.

Untuk database SQLite lama yang sudah memiliki tabel `pembayaran` dengan `id_keanggotaan NOT NULL`, lihat `migration_sqlite.sql`. **Cadangkan database terlebih dahulu** sebelum menjalankan migrasi. Migrasi membangun ulang tabel pembayaran agar FK dapat NULL dan merekonstruksi kunjungan harian dari transaksi lama yang dapat dikenali.

## Akun demo pertama

| Peran | Username | Password |
|---|---|---|
| Owner | `owner` | `owner123` |
| Kasir | `kasir01` | `kasir123` |

Ganti password demo sebelum aplikasi digunakan secara nyata. Akun demo hanya dibuat ketika tabel pengguna masih kosong.

## Layar yang tersedia (mengikuti rancangan UI)

- **Login** layar terbagi dua, dengan opsi "Ingat akun di perangkat ini".
- **Ringkasan**: kartu statistik, grafik pembayaran 7 hari, aksi cepat, dan pembayaran terbaru.
- **Keanggotaan**: daftar dengan pencarian, filter kategori/status, dan paginasi (8 baris per halaman).
- **Registrasi anggota**: tarif, tanggal berakhir, dan ringkasan pembayaran pertama terisi otomatis.
- **Detail & perpanjangan**: informasi anggota, riwayat pembayaran, perhitungan periode otomatis, dan dialog konfirmasi. Tombol *Catat check-in hari ini* ada di kartu profil anggota.
- **Pembayaran**: statistik hari ini, riwayat dengan filter (nama/ID, jenis, tanggal), dan formulir pembayaran harian.
- **Tarif keanggotaan** (Owner): daftar versi tarif dan formulir tarif baru.
- **Kelola akun** (Owner): daftar pengguna, filter, buat akun Kasir, aktifkan/nonaktifkan akun.
- Dialog konfirmasi/sukses/galat dan keadaan kosong (belum ada data, data tidak ditemukan).

Menu Owner (Tarif keanggotaan dan Kelola akun) tidak tampil untuk Kasir.

## Struktur kode

- `MainApp.java` — semua layar dan navigasi.
- `Launcher.java` — titik masuk untuk tombol Run di VS Code.
- `ui/` — `Ui` (komponen bersama), `Icons` (ikon SVG), `Fmt` (format tanggal/rupiah Indonesia).
- `service/GymService.java` — aturan bisnis dan query database.
- `resources/com/gymbarcelona/app.css` — seluruh tampilan.

## Catatan

Fitur edit data anggota, penghapusan, laporan/ekspor, notifikasi, dan ganti password belum dibuat. Ikon pencarian di topbar membuka daftar anggota, dan ikon lonceng baru menampilkan pesan bahwa belum ada notifikasi. Tabel `kunjungan` adalah tambahan yang direkomendasikan untuk mendukung metrik kunjungan dashboard.

Jika ingin memakai MySQL, struktur tabel dan service JDBC dapat dipindahkan; konfigurasi koneksi pada `data/Database.java` perlu diganti.
