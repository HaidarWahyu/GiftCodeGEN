import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Locale;

// Mengukur waktu tiap operasi untuk beberapa ukuran data.
// Angkanya tergantung laptop, jadi jalankan sendiri sebelum dimasukkan ke paper.
public class TesKecepatan {
    private static final int[] UKURAN = {64, 1024, 16 * 1024, 256 * 1024, 1024 * 1024};
    private static final int PEMANASAN_AWAL = 3000; // supaya JIT Java sudah panas sebelum baris pertama
    private static final int PEMANASAN = 200;
    private static final int ULANGAN = 200;
    private static final byte[] AAD = "data tambahan".getBytes();

    private interface Operasi {
        void jalankan() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        jalankan();
    }

    static void jalankan() throws Exception {
        TesFungsi.mulai();
        KunciRahasia kunci = KunciRahasia.buatBaru();
        LayananKode layanan = TesFungsi.siapkanLayanan();

        TesFungsi.cetak("=== TES KECEPATAN ===");
        TesFungsi.cetak("Pemanasan awal " + PEMANASAN_AWAL + "x, per baris " + PEMANASAN + "x, diukur " + ULANGAN + "x per baris\n");
        TesFungsi.cetak(String.format("%-16s %10s %14s %14s %12s",
                "Operasi", "Byte", "Median (us)", "Rata2 (us)", "MB/detik"));

        panaskan(kunci);
        for (int ukuran : UKURAN) {
            byte[] data = new byte[ukuran];
            new SecureRandom().nextBytes(data);
            KriptoHelper.HasilEnkripsi enkripsi = KriptoHelper.enkripsi(data, AAD, kunci.getKunciAes());
            byte[] ttd = TandaTanganStruk.tandaTangani(data, kunci.getKunciPrivat());

            ukur("HMAC-SHA256", ukuran, () -> KriptoHelper.hmac(data, kunci.getKunciHmac()));
            ukur("AES-GCM enkripsi", ukuran, () -> KriptoHelper.enkripsi(data, AAD, kunci.getKunciAes()));
            ukur("AES-GCM dekripsi", ukuran,
                    () -> KriptoHelper.dekripsi(enkripsi.nonce, enkripsi.data, AAD, kunci.getKunciAes()));
            ukur("Ed25519 ttd", ukuran, () -> TandaTanganStruk.tandaTangani(data, kunci.getKunciPrivat()));
            ukur("Ed25519 periksa", ukuran, () -> TandaTanganStruk.periksa(data, ttd, kunci.getKunciPublik()));
        }

        // Alur lengkap termasuk database
        String[] kode = new String[PEMANASAN + ULANGAN];
        int[] nomor = {0, 0};
        ukur("Beli + database", 0, () -> kode[nomor[0]++] = layanan.beli(new SaldoVoucher(50000)).kodeAsli);
        ukur("Tukar + database", 0, () -> layanan.tukar(kode[nomor[1]++]));

        TesFungsi.simpanLaporan("TesKecepatan");
    }

    private static void panaskan(KunciRahasia kunci) throws Exception {
        byte[] data = new byte[1024];
        for (int i = 0; i < PEMANASAN_AWAL; i++) {
            KriptoHelper.hmac(data, kunci.getKunciHmac());
            KriptoHelper.HasilEnkripsi e = KriptoHelper.enkripsi(data, AAD, kunci.getKunciAes());
            KriptoHelper.dekripsi(e.nonce, e.data, AAD, kunci.getKunciAes());
            byte[] ttd = TandaTanganStruk.tandaTangani(data, kunci.getKunciPrivat());
            TandaTanganStruk.periksa(data, ttd, kunci.getKunciPublik());
        }
    }

    private static void ukur(String nama, int ukuran, Operasi operasi) throws Exception {
        for (int i = 0; i < PEMANASAN; i++) {
            operasi.jalankan();
        }
        double[] waktu = new double[ULANGAN];
        for (int i = 0; i < ULANGAN; i++) {
            long mulai = System.nanoTime();
            operasi.jalankan();
            waktu[i] = (System.nanoTime() - mulai) / 1000.0;
        }
        Arrays.sort(waktu);
        double median = (waktu[ULANGAN / 2 - 1] + waktu[ULANGAN / 2]) / 2;
        double rata = Arrays.stream(waktu).average().orElse(0);
        // byte per mikrodetik = MB per detik
        String kecepatan = ukuran == 0 ? "-" : String.format(Locale.ROOT, "%.1f", ukuran / median);
        TesFungsi.cetak(String.format(Locale.ROOT, "%-16s %10s %14.1f %14.1f %12s",
                nama, ukuran == 0 ? "-" : String.valueOf(ukuran), median, rata, kecepatan));
    }
}
