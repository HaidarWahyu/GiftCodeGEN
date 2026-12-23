// Satu pembelian di tab Riwayat: data kode, struk, dan waktu tukarnya
public class Riwayat {
    private final KodeHadiah data;
    private final Struk struk;
    private final KriptoHelper.HasilEnkripsi kodeTerenkripsi;
    private final String waktuTukar;

    public Riwayat(KodeHadiah data, Struk struk,
                   KriptoHelper.HasilEnkripsi kodeTerenkripsi, String waktuTukar) {
        this.data = data;
        this.struk = struk;
        this.kodeTerenkripsi = kodeTerenkripsi;
        this.waktuTukar = waktuTukar;
    }

    public String getStatus() {
        if (data.isSudahDipakai()) {
            return "Sudah ditukar";
        }
        return data.isKedaluwarsa() ? "Kedaluwarsa" : "Belum ditukar";
    }

    public KodeHadiah getData() {
        return data;
    }

    public Struk getStruk() {
        return struk;
    }

    // null kalau dibeli dengan versi aplikasi yang belum menyimpan kode terenkripsi
    public KriptoHelper.HasilEnkripsi getKodeTerenkripsi() {
        return kodeTerenkripsi;
    }

    // null kalau belum ditukar
    public String getWaktuTukar() {
        return waktuTukar;
    }
}
