import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Objects;

// Tes pemakaian normal. Hasilnya juga disimpan ke results/TesFungsi.txt
public class TesFungsi {
    private static final StringBuilder laporan = new StringBuilder();
    private static int lulus = 0;
    private static int gagal = 0;

    public static void main(String[] args) throws Exception {
        if (!jalankan()) {
            System.exit(1);
        }
    }

    // Mengembalikan true kalau semua cek lulus
    static boolean jalankan() throws Exception {
        mulai();
        LayananKode layanan = siapkanLayanan();
        cetak("=== TES FUNGSI NORMAL ===");

        // Kode
        String kode = PembuatKode.buatKode();
        cek("Format kode XXXX-XXXX-XXXX-XXXX", true, kode.matches("([A-HJ-NP-Z2-9]{4}-){3}[A-HJ-NP-Z2-9]{4}"));

        int saldoAwal = layanan.hitungSaldo();

        // Beli dan tukar game
        LayananKode.HasilBeli game = layanan.beli(new KunciGame("Game Tes", 1000));
        KunciGame isiGame = (KunciGame) layanan.bukaHadiah(game.data);
        LayananKode.HasilTukar tukarGame = layanan.tukar(game.kodeAsli);
        cek("Tukar kode game", LayananKode.StatusTukar.BERHASIL, tukarGame.status);
        cek("Kunci game sama dengan saat dibeli", isiGame.getKunciAktivasi(),
                ((KunciGame) tukarGame.hadiah).getKunciAktivasi());

        // Beli dan tukar voucher, kodenya diketik huruf kecil tanpa tanda hubung
        LayananKode.HasilBeli voucher = layanan.beli(new SaldoVoucher(50000));
        LayananKode.HasilTukar tukarVoucher =
                layanan.tukar(voucher.kodeAsli.toLowerCase().replace("-", " "));
        cek("Tukar voucher dengan huruf kecil dan spasi", LayananKode.StatusTukar.BERHASIL, tukarVoucher.status);
        cek("Nominal voucher", 50000, ((SaldoVoucher) tukarVoucher.hadiah).getNominal());

        cek("Saldo bertambah setelah voucher ditukar", saldoAwal + 50000, layanan.hitungSaldo());

        // Riwayat: pembelian lama tetap ada setelah ada pembelian baru
        LayananKode.HasilBeli baru = layanan.beli(new KunciGame("Game Baru", 2000));
        LayananKode.HasilBeli contoh = layanan.beliContoh(new KunciGame("Game Contoh", 3000));
        Riwayat riwayatGame = cari(layanan, game);
        Riwayat riwayatBaru = cari(layanan, baru);
        cek("Kode lama bisa dilihat lagi", game.kodeAsli,
                layanan.bukaKode(riwayatGame.getData().getSidikKode(), riwayatGame.getKodeTerenkripsi()));
        cek("Struk lama sama persis", game.struk.getIsi(), riwayatGame.getStruk().getIsi());
        cek("Harga di riwayat", "Rp1000", riwayatGame.getStruk().ambil("Harga"));
        cek("Status game yang sudah ditukar", "Sudah ditukar", riwayatGame.getStatus());
        cek("Waktu tukar tercatat", true, riwayatGame.getWaktuTukar() != null);
        cek("Status game yang baru dibeli", "Belum ditukar", riwayatBaru.getStatus());
        cek("Contoh dari Simulasi tidak masuk riwayat", null, cari(layanan, contoh));

        // Struk
        cek("Struk asli diterima", true,
                layanan.periksaStruk(game.struk.getIsi(), game.struk.getTandaTangan()));
        cek("Struk tidak memuat kode asli", false, game.struk.getIsi().contains(game.kodeAsli));

        // Kunci yang disimpan ke file harus bisa dibaca lagi
        Path folder = Files.createTempDirectory("kunci-tes");
        KunciRahasia pertama = KunciRahasia.muatAtauBuat(folder);
        KunciRahasia kedua = KunciRahasia.muatAtauBuat(folder);
        String sidik = KriptoHelper.hitungSidik(kode, pertama.getKunciHmac());
        cek("Kunci dari file tetap sama", sidik, KriptoHelper.hitungSidik(kode, kedua.getKunciHmac()));
        String ttd = TandaTanganStruk.tandaTangani("tes", pertama.getKunciPrivat());
        cek("Kunci publik dari file cocok", true,
                TandaTanganStruk.periksa("tes", ttd, kedua.getKunciPublik()));
        Files.delete(folder.resolve("kode.key")); // folder kunci dari versi lama
        KunciRahasia lama = KunciRahasia.muatAtauBuat(folder);
        cek("Folder kunci versi lama tetap bisa dipakai", sidik,
                KriptoHelper.hitungSidik(kode, lama.getKunciHmac()));
        for (String nama : new String[]{"hmac.key", "aes.key", "kode.key", "struk_privat.key", "struk_publik.key"}) {
            Files.delete(folder.resolve(nama));
        }
        Files.delete(folder);

        return selesai("TesFungsi");
    }

    private static Riwayat cari(LayananKode layanan, LayananKode.HasilBeli beli) throws Exception {
        for (Riwayat r : layanan.ambilRiwayat()) {
            if (r.getData().getIdKode() == beli.data.getIdKode()) {
                return r;
            }
        }
        return null;
    }

    // ===== Dipakai juga oleh TesSerangan dan TesKecepatan =====

    // Mengosongkan laporan dan hitungan dari tes sebelumnya
    static void mulai() {
        laporan.setLength(0);
        lulus = 0;
        gagal = 0;
    }

    static LayananKode siapkanLayanan() throws Exception {
        DatabaseHelper.pakaiDatabaseTes();
        DatabaseHelper.siapkanDatabase();
        return new LayananKode(KunciRahasia.buatBaru(), new KodeDAO());
    }

    static void cek(String nama, Object harapan, Object aktual) {
        boolean cocok = Objects.equals(harapan, aktual);
        if (cocok) {
            lulus++;
        } else {
            gagal++;
        }
        cetak((cocok ? "[LULUS] " : "[GAGAL] ") + nama
                + "\n        harapan: " + harapan + "\n        aktual : " + aktual);
    }

    static void cetak(String baris) {
        System.out.println(baris);
        laporan.append(baris).append('\n');
    }

    static boolean selesai(String namaTes) throws IOException {
        cetak("\nLulus: " + lulus + ", Gagal: " + gagal);
        simpanLaporan(namaTes);
        return gagal == 0;
    }

    static void simpanLaporan(String namaTes) throws IOException {
        String kepala = "Dijalankan: " + LocalDateTime.now().withNano(0) + "\n"
                + InfoKomputer.ambil() + "\n";
        Path folder = Path.of("results");
        Files.createDirectories(folder);
        Files.writeString(folder.resolve(namaTes + ".txt"), kepala + laporan, StandardCharsets.UTF_8);
        System.out.println("Hasil disimpan di results/" + namaTes + ".txt");
    }
}
