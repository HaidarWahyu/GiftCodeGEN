import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

// Alur utama: beli kode dan tukar kode
public class LayananKode {
    private static final long MASA_BERLAKU_DETIK = 30L * 24 * 60 * 60; // 30 hari

    private final KunciRahasia kunci;
    private final KodeDAO kodeDAO;

    public enum StatusTukar {
        BERHASIL, KODE_SALAH, SUDAH_DIPAKAI, KEDALUWARSA, DATA_DIUBAH
    }

    public static class HasilBeli {
        public final String kodeAsli; // di database hanya ada sidik dan versi terenkripsinya
        public final KriptoHelper.HasilEnkripsi kodeTerenkripsi;
        public final KodeHadiah data;
        public final Struk struk;

        HasilBeli(String kodeAsli, KriptoHelper.HasilEnkripsi kodeTerenkripsi, KodeHadiah data, Struk struk) {
            this.kodeAsli = kodeAsli;
            this.kodeTerenkripsi = kodeTerenkripsi;
            this.data = data;
            this.struk = struk;
        }
    }

    public static class HasilTukar {
        public final StatusTukar status;
        public final Hadiah hadiah; // null kalau gagal

        HasilTukar(StatusTukar status, Hadiah hadiah) {
            this.status = status;
            this.hadiah = hadiah;
        }

        public String getPesan() {
            switch (status) {
                case BERHASIL:
                    return "Kode berhasil ditukar.";
                case KODE_SALAH:
                    return "Kode tidak ditemukan.";
                case SUDAH_DIPAKAI:
                    return "Kode ini sudah pernah dipakai.";
                case KEDALUWARSA:
                    return "Kode ini sudah kedaluwarsa.";
                default:
                    return "Data hadiah tidak lolos pemeriksaan AES-GCM, penukaran dibatalkan.";
            }
        }
    }

    public LayananKode(KunciRahasia kunci, KodeDAO kodeDAO) {
        this.kunci = kunci;
        this.kodeDAO = kodeDAO;
    }

    public HasilBeli beli(Hadiah pilihan) throws SQLException, GeneralSecurityException {
        return beli(pilihan, MASA_BERLAKU_DETIK, false);
    }

    // Pembelian contoh untuk tab Simulasi, tidak muncul di riwayat
    public HasilBeli beliContoh(Hadiah pilihan) throws SQLException, GeneralSecurityException {
        return beli(pilihan, MASA_BERLAKU_DETIK, true);
    }

    public HasilBeli beli(Hadiah pilihan, long masaBerlakuDetik, boolean simulasi)
            throws SQLException, GeneralSecurityException {
        Hadiah hadiah = pilihan;
        if (pilihan instanceof KunciGame) {
            hadiah = ((KunciGame) pilihan).denganKunciBaru();
        }

        // 1. Kode acak dan sidiknya
        String kodeAsli = PembuatKode.buatKode();
        String sidik = KriptoHelper.hitungSidik(kodeAsli, kunci.getKunciHmac());

        // Kode juga dienkripsi supaya pembeli bisa melihatnya lagi di riwayat
        KriptoHelper.HasilEnkripsi kodeTerenkripsi = KriptoHelper.enkripsi(
                kodeAsli.getBytes(StandardCharsets.UTF_8), dataTambahanKode(sidik), kunci.getKunciKode());

        // 2. Enkripsi hadiah, sekaligus diikat ke sidik, nama, dan tanggal kedaluwarsanya
        long kedaluwarsa = Instant.now().getEpochSecond() + masaBerlakuDetik;
        byte[] dataTambahan = KodeHadiah.buatDataTambahan(sidik, hadiah.getNama(), kedaluwarsa);
        KriptoHelper.HasilEnkripsi enkripsi = KriptoHelper.enkripsi(
                hadiah.keTeks().getBytes(StandardCharsets.UTF_8), dataTambahan, kunci.getKunciAes());

        // 3. Struk yang ditandatangani
        String idStruk = UUID.randomUUID().toString();
        String waktu = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String isi = Struk.buatIsi(idStruk, sidik, hadiah, waktu);
        Struk struk = new Struk(idStruk, isi, TandaTanganStruk.tandaTangani(isi, kunci.getKunciPrivat()));

        // 4. Simpan
        KodeHadiah data = new KodeHadiah(0, sidik, hadiah.getNama(), kedaluwarsa,
                enkripsi.nonce, enkripsi.data, false);
        int idKode = kodeDAO.simpanPembelian(data, kodeTerenkripsi, struk, simulasi);
        data = new KodeHadiah(idKode, sidik, hadiah.getNama(), kedaluwarsa,
                enkripsi.nonce, enkripsi.data, false);
        return new HasilBeli(kodeAsli, kodeTerenkripsi, data, struk);
    }

    // Cek, dekripsi, dan tandai terpakai semuanya dalam satu transaksi
    public HasilTukar tukar(String kodeInput) throws SQLException, GeneralSecurityException {
        String sidik = KriptoHelper.hitungSidik(kodeInput, kunci.getKunciHmac());

        try (Connection conn = DatabaseHelper.getConnection()) {
            conn.setAutoCommit(false);
            try {
                HasilTukar hasil = prosesTukar(conn, sidik);
                if (hasil.status == StatusTukar.BERHASIL) {
                    conn.commit();
                } else {
                    conn.rollback();
                }
                return hasil;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private HasilTukar prosesTukar(Connection conn, String sidik) throws SQLException {
        KodeHadiah data = kodeDAO.cariDanKunci(conn, sidik);
        if (data == null) {
            return new HasilTukar(StatusTukar.KODE_SALAH, null);
        }
        if (data.isSudahDipakai()) {
            return new HasilTukar(StatusTukar.SUDAH_DIPAKAI, null);
        }

        // Dekripsi dulu, baru cek tanggal. Dengan begitu tanggalnya sudah pasti asli.
        Hadiah hadiah;
        try {
            hadiah = bukaHadiah(data);
        } catch (GeneralSecurityException e) {
            return new HasilTukar(StatusTukar.DATA_DIUBAH, null);
        }
        if (data.isKedaluwarsa()) {
            return new HasilTukar(StatusTukar.KEDALUWARSA, null);
        }
        if (!kodeDAO.tandaiSudahDipakai(conn, data.getIdKode())) {
            return new HasilTukar(StatusTukar.SUDAH_DIPAKAI, null);
        }
        return new HasilTukar(StatusTukar.BERHASIL, hadiah);
    }

    public Hadiah bukaHadiah(KodeHadiah data) throws GeneralSecurityException {
        byte[] teks = KriptoHelper.dekripsi(data.getNonce(), data.getHadiahTerenkripsi(),
                data.getDataTambahan(), kunci.getKunciAes());
        return Hadiah.dariTeks(new String(teks, StandardCharsets.UTF_8));
    }

    // ===== Riwayat =====

    public List<Riwayat> ambilRiwayat() throws SQLException {
        return kodeDAO.ambilRiwayat();
    }

    // Dipanggil hanya saat pembeli menekan "Tampilkan kode"
    public String bukaKode(String sidik, KriptoHelper.HasilEnkripsi kodeTerenkripsi)
            throws GeneralSecurityException {
        byte[] kode = KriptoHelper.dekripsi(kodeTerenkripsi.nonce, kodeTerenkripsi.data,
                dataTambahanKode(sidik), kunci.getKunciKode());
        return new String(kode, StandardCharsets.UTF_8);
    }

    // Mengikat kode terenkripsi ke barisnya, jadi tidak bisa dipindah ke baris lain
    private static byte[] dataTambahanKode(String sidik) {
        return ("KODE|" + sidik).getBytes(StandardCharsets.UTF_8);
    }

    // Saldo adalah jumlah semua voucher yang sudah ditukar
    public int hitungSaldo() throws SQLException {
        int saldo = 0;
        for (Riwayat r : ambilRiwayat()) {
            if (!r.getData().isSudahDipakai()) {
                continue;
            }
            try {
                Hadiah hadiah = bukaHadiah(r.getData());
                if (hadiah instanceof SaldoVoucher) {
                    saldo += ((SaldoVoucher) hadiah).getNominal();
                }
            } catch (GeneralSecurityException e) {
                // Data yang tidak lolos pemeriksaan tidak ikut dihitung
            }
        }
        return saldo;
    }

    public boolean periksaStruk(String isi, String tandaTangan) throws GeneralSecurityException {
        return TandaTanganStruk.periksa(isi, tandaTangan, kunci.getKunciPublik());
    }
}
