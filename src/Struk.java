// Bukti pembelian yang ditandatangani toko dengan Ed25519
public class Struk {
    private final String idStruk;
    private final String isi;
    private final String tandaTangan;

    public Struk(String idStruk, String isi, String tandaTangan) {
        this.idStruk = idStruk;
        this.isi = isi;
        this.tandaTangan = tandaTangan;
    }

    // Isi struk memakai sidik kode, bukan kode asli, supaya struk aman diperlihatkan
    public static String buatIsi(String idStruk, String sidikKode, Hadiah hadiah, String waktu) {
        return "ID Struk : " + idStruk + "\n"
                + "Hadiah   : " + hadiah.getNama() + "\n"
                + "Harga    : Rp" + hadiah.getHarga() + "\n"
                + "Waktu    : " + waktu + "\n"
                + "Sidik    : " + sidikKode;
    }

    // Mengambil satu baris isi struk, misalnya ambil("Harga")
    public String ambil(String label) {
        for (String baris : isi.split("\n")) {
            if (baris.startsWith(label)) {
                return baris.substring(baris.indexOf(':') + 1).trim();
            }
        }
        return "-";
    }

    public String getIdStruk() {
        return idStruk;
    }

    public String getIsi() {
        return isi;
    }

    public String getTandaTangan() {
        return tandaTangan;
    }
}
