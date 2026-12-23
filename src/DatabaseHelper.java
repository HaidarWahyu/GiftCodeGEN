import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class DatabaseHelper {
    private static final Path FILE_PENGATURAN = Path.of("db.properties");
    private static final Path FILE_SQL = Path.of("database", "db_kode_hadiah.sql");

    private static String namaDatabase = "db_kode_hadiah";

    private DatabaseHelper() {
    }

    // Tes memakai database terpisah supaya data aplikasi tidak ikut berubah
    public static void pakaiDatabaseTes() {
        namaDatabase = "db_kode_hadiah_tes";
    }

    public static Connection getConnection() throws SQLException {
        return buka(namaDatabase);
    }

    // Membuat database dan tabel kalau belum ada
    public static void siapkanDatabase() throws SQLException, IOException {
        try (Connection conn = buka(""); Statement st = conn.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS " + namaDatabase);
        }
        StringBuilder sql = new StringBuilder();
        for (String baris : Files.readAllLines(FILE_SQL, StandardCharsets.UTF_8)) {
            if (!baris.startsWith("--")) {
                sql.append(baris).append('\n');
            }
        }
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            for (String perintah : sql.toString().split(";")) {
                if (!perintah.isBlank()) {
                    st.executeUpdate(perintah);
                }
            }
            // Database dari versi aplikasi sebelumnya belum punya kolom ini
            tambahKolom(conn, "nonce_kode", "VARBINARY(12) NULL");
            tambahKolom(conn, "kode_terenkripsi", "VARBINARY(64) NULL");
            tambahKolom(conn, "simulasi", "BOOLEAN NOT NULL DEFAULT FALSE");
        }
    }

    private static void tambahKolom(Connection conn, String nama, String tipe) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(namaDatabase, null, "kode_hadiah", nama)) {
            if (rs.next()) {
                return;
            }
        }
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("ALTER TABLE kode_hadiah ADD COLUMN " + nama + " " + tipe);
        }
    }

    private static Connection buka(String database) throws SQLException {
        Properties atur = bacaPengaturan();
        String url = "jdbc:mysql://" + atur.getProperty("host", "localhost")
                + ":" + atur.getProperty("port", "3306") + "/" + database
                + "?connectTimeout=5000";
        return DriverManager.getConnection(url,
                atur.getProperty("user", "root"), atur.getProperty("password", ""));
    }

    // Tanpa db.properties, dipakai root tanpa password (bawaan XAMPP)
    private static Properties bacaPengaturan() throws SQLException {
        Properties atur = new Properties();
        if (Files.exists(FILE_PENGATURAN)) {
            try (Reader pembaca = Files.newBufferedReader(FILE_PENGATURAN, StandardCharsets.UTF_8)) {
                atur.load(pembaca);
            } catch (IOException e) {
                throw new SQLException("db.properties tidak bisa dibaca", e);
            }
        }
        return atur;
    }
}
