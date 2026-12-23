# Toko Kode Hadiah

Aplikasi demo untuk membeli dan menukar kode hadiah (kunci game dan voucher saldo) dengan perlindungan kriptografi.

| | |
|---|---|
| **Nama** | Haidar Wahyu Yasari |
| **NIM** | F1D02410114 |
| **Repo** | https://github.com/HaidarWahyu/GiftCodeGEN |
| **Mata kuliah** | Kriptografi dan Keamanan Informasi (MKL1304132), Teknik Informatika, Universitas Mataram |

Ini simulasi untuk tugas kuliah, bukan toko resmi, dan tidak terhubung dengan Steam atau penerbit game. Tidak ada pembayaran sungguhan dan semua kunci aktivasi hanya contoh.

## Tujuan

Kode hadiah bernilai seperti uang: siapa pun yang tahu kodenya bisa memakainya. Proyek ini menunjukkan cara:

1. menjaga kode tetap rahasia walaupun isi database bocor;
2. mendeteksi data hadiah yang diubah langsung di database;
3. memastikan satu kode hanya bisa ditukar sekali;
4. membuktikan keaslian struk pembelian.

## Fitur

| Tab | Kegunaan |
|---|---|
| **Toko** | Pilih game atau voucher, lalu dapat kode dan struk bertanda tangan. |
| **Tukar** | Masukkan kode untuk mendapat kunci game atau saldo. |
| **Riwayat** | Lihat semua pembelian, status, struk, dan kode lama. |
| **Simulasi** | Lihat hasil setiap langkah kriptografi dan coba empat serangan. |

## Algoritma

| Kebutuhan | Mekanisme | Parameter |
|---|---|---|
| Kode tidak bisa ditebak | `SecureRandom` | 16 karakter dari 32 pilihan = 80 bit |
| Mencari kode tanpa menyimpan teks aslinya | HMAC-SHA256 | kunci 256 bit |
| Merahasiakan hadiah dan kode, serta mendeteksi perubahan | AES-256-GCM | nonce acak 96 bit, tag 128 bit, data tambahan (AAD) |
| Membuktikan keaslian struk | Ed25519 | pasangan kunci privat dan publik |

Semuanya memakai library kriptografi bawaan Java. Alasan pemilihan, model ancaman, dan pengelolaan kunci dijelaskan di [docs/desain.md](docs/desain.md).

## Arsitektur

![Diagram arsitektur](docs/gambar/arsitektur.png)

| Bagian | Class |
|---|---|
| Tampilan | `App`, `MainFrame`, `PanelToko`, `PanelTukar`, `PanelRiwayat`, `PanelSimulasi` |
| Alur beli dan tukar | `LayananKode` |
| Kriptografi | `PembuatKode`, `KriptoHelper`, `TandaTanganStruk`, `KunciRahasia` |
| Database | `DatabaseHelper`, `KodeDAO` |
| Data | `Hadiah` (abstract), `KunciGame`, `SaldoVoucher`, `KodeHadiah`, `Struk`, `Riwayat` |

```
src/        kode aplikasi
tests/      tes fungsi, serangan, dan kecepatan
results/    bukti hasil tes
docs/       desain, diagram, dan gambar aplikasi
examples/   contoh input dan output
database/   skema tabel
lib/        driver MySQL
```

## Prasyarat

- JDK 17 atau lebih baru
- MySQL 8 atau MariaDB, misalnya dari XAMPP
- VS Code dengan Extension Pack for Java (tidak wajib)

Daftar versi ada di [DEPENDENCIES.md](DEPENDENCIES.md).

## Instalasi dan konfigurasi

1. Unduh atau clone repo ini: `git clone https://github.com/HaidarWahyu/GiftCodeGEN.git`
2. Nyalakan MySQL. Database dan tabel dibuat otomatis saat aplikasi pertama kali dibuka.
3. Tanpa pengaturan tambahan, aplikasi memakai `root` tanpa password di `localhost:3306` (bawaan XAMPP). Kalau berbeda, salin `db.properties.example` menjadi `db.properties`, lalu isi.

## Menjalankan aplikasi

**Dengan VS Code:** buka folder proyek ini langsung, buka `src/App.java`, lalu klik **Run**.

**Dengan terminal,** dari folder proyek:

```
javac -encoding UTF-8 -cp "lib/*" -d bin src/*.java tests/*.java
java -cp "bin;lib/*" App
```

Di Linux atau macOS, ganti `bin;lib/*` menjadi `bin:lib/*`.

## Panduan pemakaian

**1. Beli.** Di tab Toko, pilih barang lalu klik **Beli (simulasi)**. Kode dan struk muncul di kanan. Klik **Salin kode**.

![Tab Toko](docs/gambar/tab-toko.png)

**2. Tukar.** Di tab Tukar, tempel kode lalu klik **Tukar**. Huruf kecil, spasi, dan tanda hubung tidak berpengaruh. Kode berlaku 30 hari dan hanya bisa dipakai sekali.

![Tab Tukar](docs/gambar/tab-tukar.png)

**3. Lihat riwayat.** Di tab Riwayat, pilih satu baris untuk melihat detailnya. Klik **Tampilkan kode** untuk membuka kode. Isi hadiah baru terlihat setelah kode ditukar.

![Tab Riwayat](docs/gambar/tab-riwayat.png)

Baris seperti "Petualangan Lombok" di gambar berasal dari pembelian dengan versi awal aplikasi, sebelum daftar game diganti.

**4. Coba simulasi.** Klik **Buat kode contoh** untuk melihat setiap langkah kriptografi, lalu klik salah satu tombol serangan. Contoh dari tab ini tidak masuk ke Riwayat.

![Tab Simulasi](docs/gambar/tab-simulasi.png)

Contoh input dan output ada di [examples/contoh-input-output.txt](examples/contoh-input-output.txt).

## Pengujian

Buka `tests/TesSemua.java` lalu klik **Run**, atau dari terminal setelah kompilasi:

```
java -cp "bin;lib/*" TesSemua
```

Data tes dibuat oleh program tes sendiri di database terpisah, `db_kode_hadiah_tes`. Hasil baru ditulis ke `results/`, dan gabungannya ada di `results/HasilLengkap.txt`.

### Hasil

Dijalankan pada 23 Desember 2026 di Windows 11, Intel Core Ultra 7 258V, RAM 31,5 GB, Java 25.0.5.1, dan MariaDB 10.4.32.

| Tes | Isi | Hasil |
|---|---|---|
| `TesFungsi` | beli, tukar, saldo, riwayat, struk, dan file kunci | 18 dari 18 lulus |
| `TesSerangan` | kode salah, pemakaian ulang, data diubah, kunci salah, struk palsu | 15 dari 15 lulus |

Median waktu dari 200 pengukuran, dalam mikrodetik:

| Operasi | 64 B | 1 KB | 16 KB | 256 KB | 1 MB |
|---|---:|---:|---:|---:|---:|
| HMAC-SHA256 | 0,6 | 0,8 | 4,5 | 60,9 | 249,5 |
| AES-GCM enkripsi | 1,7 | 1,7 | 4,3 | 75,1 | 175,2 |
| AES-GCM dekripsi | 1,2 | 1,4 | 3,6 | 41,0 | 169,9 |
| Ed25519 tanda tangan | 366,8 | 368,2 | 377,4 | 504,3 | 1097,5 |
| Ed25519 pemeriksaan | 398,5 | 383,0 | 385,0 | 491,7 | 783,9 |

Termasuk database, satu pembelian butuh 3,26 ms dan satu penukaran 2,43 ms (median).

Laporan aslinya ada di [results/laptop-haidar](results/laptop-haidar). Angka kecepatan akan berbeda di komputer lain.

## Pengelolaan kunci

Folder `kunci/` dibuat otomatis saat aplikasi pertama kali dibuka dan sudah masuk `.gitignore`. Jangan diunggah atau dibagikan. Kalau folder ini hilang, kode yang sudah dibeli tidak bisa ditukar lagi.

## Batasan

- Kunci disimpan sebagai file biasa di laptop yang sama. Orang yang menguasai laptop itu bisa membacanya.
- Database ditambah folder `kunci/` cukup untuk membuka semua kode.
- Kolom `status` tidak dilindungi kriptografi. Penyerang yang bisa menulis ke database bisa mengembalikan status kode menjadi `BELUM_DIPAKAI`, lalu memakainya lagi.
- Nama hadiah, tanggal kedaluwarsa, status, dan isi struk tidak dienkripsi. Yang dirahasiakan hanya kode dan isi hadiah.
- Tidak ada login, jadi siapa pun yang membuka aplikasi bisa melihat riwayat.
- Tidak ada batas jumlah percobaan kode. Perlindungannya hanya dari panjang kode, 80 bit acak.

## Sumber harga

Nama game asli dan harganya mengikuti harga normal Steam Indonesia pada Desember 2026, menurut [Lapakgaming](https://www.lapakgaming.com/blog/id-id/others-daftar-game-steam-winter-sale-harga-mulai-dari-9-ribuan/) dan [Katadata](https://katadata.co.id/lifestyle/varia/6b24b7dea9796/35-game-diskon-steam-winter-sale-2026-terbaik-mulai-rp10-ribuan) (data SteamDB).

## Penggunaan AI

Proyek ini dibuat dengan bantuan Claude (Anthropic). Claude menulis rancangan, kode, tes, diagram, dan dokumentasi berdasarkan ide dan arahan Haidar. Haidar menentukan topik, fitur, bahasa, dan gaya kodenya, serta menjalankan pengujian di laptopnya sendiri.
