import java.nio.charset.StandardCharsets;
import java.time.Instant;

// Satu baris tabel kode_hadiah. Kode asli sengaja tidak ada di sini.
public class KodeHadiah {
    private final int idKode;
    private final String sidikKode;
    private final String namaHadiah;
    private final long kedaluwarsa;
    private final byte[] nonce;
    private final byte[] hadiahTerenkripsi;
    private final boolean sudahDipakai;

    public KodeHadiah(int idKode, String sidikKode, String namaHadiah, long kedaluwarsa,
                      byte[] nonce, byte[] hadiahTerenkripsi, boolean sudahDipakai) {
        this.idKode = idKode;
        this.sidikKode = sidikKode;
        this.namaHadiah = namaHadiah;
        this.kedaluwarsa = kedaluwarsa;
        this.nonce = nonce;
        this.hadiahTerenkripsi = hadiahTerenkripsi;
        this.sudahDipakai = sudahDipakai;
    }

    // Data tambahan (AAD) untuk AES-GCM. Tidak dirahasiakan, tetapi kalau diubah
    // atau ditukar dengan baris lain maka dekripsi gagal.
    public static byte[] buatDataTambahan(String sidikKode, String namaHadiah, long kedaluwarsa) {
        return (sidikKode + "|" + namaHadiah + "|" + kedaluwarsa).getBytes(StandardCharsets.UTF_8);
    }

    public byte[] getDataTambahan() {
        return buatDataTambahan(sidikKode, namaHadiah, kedaluwarsa);
    }

    public boolean isKedaluwarsa() {
        return Instant.now().getEpochSecond() >= kedaluwarsa;
    }

    public int getIdKode() {
        return idKode;
    }

    public String getSidikKode() {
        return sidikKode;
    }

    public String getNamaHadiah() {
        return namaHadiah;
    }

    public long getKedaluwarsa() {
        return kedaluwarsa;
    }

    public byte[] getNonce() {
        return nonce;
    }

    public byte[] getHadiahTerenkripsi() {
        return hadiahTerenkripsi;
    }

    public boolean isSudahDipakai() {
        return sudahDipakai;
    }
}
