import com.sun.management.OperatingSystemMXBean;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;

// Data komputer untuk laporan tes. Yang tidak bisa dibaca ditulis "tidak terbaca", tidak dikira-kira.
public class InfoKomputer {
    private static final String TIDAK_TERBACA = "tidak terbaca";

    static String ambil() {
        return "Java      : " + System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")\n"
                + "OS        : " + System.getProperty("os.name") + " " + System.getProperty("os.version")
                + " (" + System.getProperty("os.arch") + ")\n"
                + "Prosesor  : " + namaProsesor() + "\n"
                + "Thread CPU: " + Runtime.getRuntime().availableProcessors() + "\n"
                + "RAM       : " + ukuranRam() + "\n"
                + "Database  : " + versiDatabase() + "\n";
    }

    private static String namaProsesor() {
        String os = System.getProperty("os.name").toLowerCase();
        try {
            if (os.contains("win")) {
                // Nama prosesor yang sama dengan yang tampil di Task Manager
                return cariBaris(new String[]{"reg", "query",
                        "HKLM\\HARDWARE\\DESCRIPTION\\System\\CentralProcessor\\0",
                        "/v", "ProcessorNameString"}, "REG_SZ");
            }
            if (os.contains("mac")) {
                return cariBaris(new String[]{"sysctl", "machdep.cpu.brand_string"}, ":");
            }
            for (String baris : Files.readAllLines(Path.of("/proc/cpuinfo"))) {
                if (baris.startsWith("model name")) {
                    return baris.substring(baris.indexOf(':') + 1).trim();
                }
            }
        } catch (IOException e) {
            // lanjut ke bawah
        }
        return TIDAK_TERBACA;
    }

    // Menjalankan perintah lalu mengambil teks setelah tanda tertentu
    private static String cariBaris(String[] perintah, String tanda) throws IOException {
        Process proses = new ProcessBuilder(perintah).redirectErrorStream(true).start();
        String hasil = TIDAK_TERBACA;
        try (BufferedReader pembaca = new BufferedReader(new InputStreamReader(proses.getInputStream()))) {
            String baris;
            while ((baris = pembaca.readLine()) != null) {
                int posisi = baris.indexOf(tanda);
                if (posisi >= 0) {
                    hasil = baris.substring(posisi + tanda.length()).trim();
                }
            }
        }
        return hasil;
    }

    private static String ukuranRam() {
        if (ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean) {
            OperatingSystemMXBean os = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
            return String.format("%.1f GB", os.getTotalMemorySize() / (1024.0 * 1024 * 1024));
        }
        return TIDAK_TERBACA;
    }

    private static String versiDatabase() {
        try (Connection conn = DatabaseHelper.getConnection()) {
            return conn.getMetaData().getDatabaseProductName() + " " + conn.getMetaData().getDatabaseProductVersion();
        } catch (SQLException e) {
            return TIDAK_TERBACA;
        }
    }
}
