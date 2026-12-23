import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class KodeDAO {

    // Kode dan struk disimpan dalam satu transaksi: masuk dua-duanya atau tidak sama sekali
    public int simpanPembelian(KodeHadiah kode, KriptoHelper.HasilEnkripsi kodeTerenkripsi,
                               Struk struk, boolean simulasi) throws SQLException {
        String sqlKode = "INSERT INTO kode_hadiah "
                + "(sidik_kode, nama_hadiah, nonce, hadiah_terenkripsi, kedaluwarsa, "
                + "nonce_kode, kode_terenkripsi, simulasi) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String sqlStruk = "INSERT INTO struk (id_struk, id_kode, isi_struk, tanda_tangan) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseHelper.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psKode = conn.prepareStatement(sqlKode, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psStruk = conn.prepareStatement(sqlStruk)) {
                psKode.setString(1, kode.getSidikKode());
                psKode.setString(2, kode.getNamaHadiah());
                psKode.setBytes(3, kode.getNonce());
                psKode.setBytes(4, kode.getHadiahTerenkripsi());
                psKode.setLong(5, kode.getKedaluwarsa());
                psKode.setBytes(6, kodeTerenkripsi.nonce);
                psKode.setBytes(7, kodeTerenkripsi.data);
                psKode.setBoolean(8, simulasi);
                psKode.executeUpdate();

                int idKode;
                try (ResultSet kunci = psKode.getGeneratedKeys()) {
                    if (!kunci.next()) {
                        throw new SQLException("ID kode baru tidak didapat");
                    }
                    idKode = kunci.getInt(1);
                }

                psStruk.setString(1, struk.getIdStruk());
                psStruk.setInt(2, idKode);
                psStruk.setString(3, struk.getIsi());
                psStruk.setString(4, struk.getTandaTangan());
                psStruk.executeUpdate();

                conn.commit();
                return idKode;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // FOR UPDATE mengunci baris ini sampai transaksi selesai,
    // supaya satu kode tidak bisa ditukar dua kali pada saat yang sama
    public KodeHadiah cariDanKunci(Connection conn, String sidikKode) throws SQLException {
        String sql = "SELECT id_kode, sidik_kode, nama_hadiah, kedaluwarsa, nonce, hadiah_terenkripsi, status "
                + "FROM kode_hadiah WHERE sidik_kode = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sidikKode);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return bacaKode(rs);
            }
        }
    }

    // Semua pembelian dari yang terbaru, tidak termasuk contoh dari tab Simulasi
    public List<Riwayat> ambilRiwayat() throws SQLException {
        String sql = "SELECT k.*, DATE_FORMAT(k.waktu_tukar, '%Y-%m-%d %H:%i:%s') AS teks_tukar, "
                + "s.id_struk, s.isi_struk, s.tanda_tangan "
                + "FROM kode_hadiah k JOIN struk s ON s.id_kode = k.id_kode "
                + "WHERE k.simulasi = FALSE ORDER BY k.id_kode DESC";
        List<Riwayat> daftar = new ArrayList<>();
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Struk struk = new Struk(rs.getString("id_struk"),
                        rs.getString("isi_struk"), rs.getString("tanda_tangan"));
                byte[] kode = rs.getBytes("kode_terenkripsi");
                KriptoHelper.HasilEnkripsi kodeTerenkripsi = kode == null ? null
                        : new KriptoHelper.HasilEnkripsi(rs.getBytes("nonce_kode"), kode);
                daftar.add(new Riwayat(bacaKode(rs), struk, kodeTerenkripsi, rs.getString("teks_tukar")));
            }
        }
        return daftar;
    }

    private KodeHadiah bacaKode(ResultSet rs) throws SQLException {
        return new KodeHadiah(
                rs.getInt("id_kode"),
                rs.getString("sidik_kode"),
                rs.getString("nama_hadiah"),
                rs.getLong("kedaluwarsa"),
                rs.getBytes("nonce"),
                rs.getBytes("hadiah_terenkripsi"),
                "SUDAH_DIPAKAI".equals(rs.getString("status")));
    }

    public boolean tandaiSudahDipakai(Connection conn, int idKode) throws SQLException {
        String sql = "UPDATE kode_hadiah SET status = 'SUDAH_DIPAKAI', waktu_tukar = NOW() "
                + "WHERE id_kode = ? AND status = 'BELUM_DIPAKAI'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKode);
            return ps.executeUpdate() == 1;
        }
    }

    // ===== Hanya untuk simulasi serangan: penyerang yang bisa menulis ke database =====

    public void rusakHadiah(int idKode, byte[] dataBaru) throws SQLException {
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE kode_hadiah SET hadiah_terenkripsi = ? WHERE id_kode = ?")) {
            ps.setBytes(1, dataBaru);
            ps.setInt(2, idKode);
            ps.executeUpdate();
        }
    }

    public void ubahKedaluwarsa(int idKode, long kedaluwarsaBaru) throws SQLException {
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE kode_hadiah SET kedaluwarsa = ? WHERE id_kode = ?")) {
            ps.setLong(1, kedaluwarsaBaru);
            ps.setInt(2, idKode);
            ps.executeUpdate();
        }
    }
}
