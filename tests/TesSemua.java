import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

// Cukup jalankan file ini: tes fungsi, serangan, dan kecepatan berjalan berurutan.
// Semua laporan digabung ke results/HasilLengkap.txt
public class TesSemua {
    private static final Path FOLDER = Path.of("results");

    private interface Tes {
        boolean jalankan() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        try {
            TesFungsi.siapkanLayanan();
        } catch (Exception e) {
            System.out.println("Tes belum bisa dijalankan: " + e.getMessage());
            System.out.println("Pastikan MySQL sudah menyala, db.properties benar, dan folder proyek yang dibuka.");
            System.exit(1);
        }

        String[] nama = {"TesFungsi", "TesSerangan", "TesKecepatan"};
        Tes[] tes = {TesFungsi::jalankan, TesSerangan::jalankan, () -> {
            TesKecepatan.jalankan();
            return true;
        }};

        StringBuilder ringkasan = new StringBuilder("=== RINGKASAN ===\n");
        StringBuilder isi = new StringBuilder();
        boolean semuaBerhasil = true;
        for (int i = 0; i < tes.length; i++) {
            System.out.println();
            String hasil;
            Files.deleteIfExists(FOLDER.resolve(nama[i] + ".txt")); // laporan lama tidak boleh ikut
            try {
                hasil = tes[i].jalankan() ? "BERHASIL" : "ADA YANG GAGAL";
            } catch (Exception e) {
                e.printStackTrace();
                hasil = "ERROR: " + e;
            }
            semuaBerhasil &= hasil.equals("BERHASIL");
            ringkasan.append(String.format("%-13s: %s%n", nama[i], hasil));

            Path file = FOLDER.resolve(nama[i] + ".txt");
            if (Files.exists(file)) {
                isi.append("\n########## ").append(nama[i]).append(" ##########\n")
                        .append(Files.readString(file, StandardCharsets.UTF_8));
            }
        }

        Files.createDirectories(FOLDER);
        Files.writeString(FOLDER.resolve("HasilLengkap.txt"), ringkasan.toString() + isi, StandardCharsets.UTF_8);
        System.out.println("\n" + ringkasan);
        System.out.println("Selesai. Semua hasil ada di results/HasilLengkap.txt");
        if (!semuaBerhasil) {
            System.exit(1);
        }
    }
}
