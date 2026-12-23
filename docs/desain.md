# Desain dan keamanan

![Diagram arsitektur](gambar/arsitektur.png)

## Model ancaman

**Yang dilindungi:** kode hadiah, isi hadiah, dan keaslian struk.

**Yang dipercaya:** laptop, aplikasi, dan folder `kunci/`.

**Yang tidak dipercaya:** isi database dan semua input pengguna.

| Penyerang | Perlindungan | Tes di `TesSerangan` |
|---|---|---|
| Menebak kode | 80 bit acak | Kode tebakan |
| Memakai kode dua kali | Status dicek dan diubah dalam satu transaksi | Kode dipakai dua kali |
| Membaca database | Kode dan hadiah hanya ada dalam bentuk HMAC atau terenkripsi | Dekripsi, riwayat, dan penukaran dengan kunci yang salah |
| Mengubah hadiah atau tanggal kedaluwarsa | Tag dan AAD AES-GCM | Hadiah diubah 1 bit; tanggal diperpanjang |
| Memindahkan hadiah atau kode ke baris lain | AAD berisi sidik milik baris itu | Hadiah dan kode dipindah ke baris lain |
| Memalsukan struk | Tanda tangan Ed25519 | Harga diubah; kunci publik lain; tanda tangan asal-asalan |
| Menyisipkan SQL | `PreparedStatement`, dan input di-HMAC dulu | Percobaan SQL injection |

**Di luar perlindungan:** penyerang yang menguasai laptop, dan penyerang yang mengubah kolom `status` di database.

## Alur data

### Beli

1. `PembuatKode` membuat kode acak.
2. HMAC-SHA256 menghitung sidik kode.
3. AES-256-GCM mengenkripsi kode dengan kunci khusus kode, dan mengenkripsi hadiah dengan kunci khusus hadiah.
4. Ed25519 menandatangani struk. Struk memuat sidik kode, bukan kode aslinya.
5. Data kode dan struk disimpan dalam satu transaksi.

### Tukar

1. Input dirapikan, lalu dihitung sidik HMAC-nya.
2. Baris dengan sidik itu dicari dan dikunci (`SELECT ... FOR UPDATE`).
3. Kode yang sudah dipakai ditolak.
4. Hadiah didekripsi. Kalau tag tidak cocok, penukaran dibatalkan.
5. Tanggal kedaluwarsa dicek setelah dekripsi, karena saat itu tanggalnya sudah terbukti asli.
6. Status diubah menjadi `SUDAH_DIPAKAI`, lalu transaksi disimpan.

### Riwayat

Kode didekripsi hanya saat pengguna menekan **Tampilkan kode** atau **Salin kode**. Tanda tangan struk diperiksa setiap kali detail dibuka.

## Alasan pemilihan algoritma

- **HMAC-SHA256, bukan SHA-256 biasa.** Tanpa kunci, orang yang punya salinan database tidak bisa mencocokkan tebakan kode dengan sidiknya.
- **HMAC dan enkripsi untuk kode yang sama.** Enkripsi memakai nonce acak, jadi hasilnya selalu berbeda dan tidak bisa dipakai untuk mencari. HMAC selalu sama untuk kode yang sama, jadi dipakai sebagai kunci pencarian.
- **AES-GCM.** Memberi kerahasiaan dan deteksi perubahan sekaligus.
- **Ed25519.** Struk bisa diperiksa hanya dengan kunci publik, tanpa membuka kunci rahasia.

## Parameter

| Item | Nilai |
|---|---|
| Kode | 16 karakter, 32 pilihan (tanpa I, O, 0, 1), 80 bit |
| Kunci HMAC | 256 bit |
| Kunci AES | 256 bit, dua kunci terpisah |
| Nonce GCM | 96 bit, acak dan baru untuk setiap enkripsi |
| Tag GCM | 128 bit |
| AAD hadiah | `sidik` + `nama hadiah` + `kedaluwarsa` |
| AAD kode | `KODE` + `sidik` |
| Masa berlaku kode | 30 hari |

Nonce disimpan di database karena tidak perlu rahasia, tetapi tidak boleh terpakai dua kali dengan kunci yang sama. NIST SP 800-38D membatasi nonce acak 96 bit sampai 2^32 enkripsi per kunci, jauh di atas pemakaian demo ini.

## Pengelolaan kunci

| File di `kunci/` | Kegunaan |
|---|---|
| `hmac.key` | sidik kode |
| `aes.key` | enkripsi hadiah |
| `kode.key` | enkripsi kode untuk Riwayat |
| `struk_privat.key` | menandatangani struk |
| `struk_publik.key` | memeriksa struk |

Kunci dibuat dengan `KeyGenerator` dan `KeyPairGenerator`, lalu disimpan sebagai Base64. Setiap kegunaan punya kunci sendiri. Untuk pemakaian sungguhan, kunci sebaiknya disimpan di keystore, HSM, atau layanan pengelola kunci.

Kalau sebagian file kunci hilang, aplikasi menolak dibuka supaya kunci baru tidak menggantikan kunci lama diam-diam. Pengecualiannya `kode.key`, yang dibuat baru kalau belum ada. Kode lama tetap bisa ditukar, tetapi tidak bisa ditampilkan lagi.

## Referensi teknis

- NIST FIPS 198-1, *The Keyed-Hash Message Authentication Code (HMAC)*
- NIST SP 800-38D, *Galois/Counter Mode (GCM) and GMAC*
- RFC 8032, *Edwards-Curve Digital Signature Algorithm (EdDSA)*
