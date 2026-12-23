import java.util.List;

// Induk semua hadiah yang bisa dibeli dan ditukar
public abstract class Hadiah {
    private final String nama;
    private final int harga;

    protected Hadiah(String nama, int harga) {
        // Karakter | dipakai sebagai pemisah di keTeks()
        if (nama.contains("|")) {
            throw new IllegalArgumentException("Nama hadiah tidak boleh memakai karakter |");
        }
        this.nama = nama;
        this.harga = harga;
    }

    // Isi hadiah dalam bentuk teks, teks inilah yang dienkripsi
    public abstract String keTeks();

    // Kalimat yang dilihat pengguna setelah kode berhasil ditukar
    public abstract String pesanHadiah();

    // Kebalikan dari keTeks(), dipakai setelah hadiah didekripsi
    public static Hadiah dariTeks(String teks) {
        String[] bagian = teks.split("\\|");
        switch (bagian[0]) {
            case "GAME":
                return new KunciGame(bagian[1], Integer.parseInt(bagian[2]), bagian[3]);
            case "SALDO":
                return new SaldoVoucher(Integer.parseInt(bagian[1]));
            default:
                throw new IllegalArgumentException("Jenis hadiah tidak dikenal: " + bagian[0]);
        }
    }

    // Barang yang dijual di toko. Harga normal (tanpa diskon) di Steam Indonesia, Desember 2026.
    // Kunci game dibuat acak setiap kali dibeli, hanya contoh dan tidak berlaku di Steam.
    public static List<Hadiah> daftarJualan() {
        return List.of(
                new KunciGame("Terraria", 90999),
                new KunciGame("Stardew Valley", 115999),
                new KunciGame("Hollow Knight", 130999),
                new KunciGame("Elden Ring", 599000),
                new KunciGame("Cyberpunk 2077", 699999),
                new KunciGame("Red Dead Redemption 2", 879000),
                new SaldoVoucher(50000),
                new SaldoVoucher(100000)
        );
    }

    public String getNama() {
        return nama;
    }

    public int getHarga() {
        return harga;
    }

    @Override
    public String toString() {
        return nama + " - Rp" + harga;
    }
}
