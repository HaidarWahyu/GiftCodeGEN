public class KunciGame extends Hadiah {
    // null selama game masih di etalase, diisi saat dibeli
    private final String kunciAktivasi;

    public KunciGame(String nama, int harga) {
        this(nama, harga, null);
    }

    public KunciGame(String nama, int harga, String kunciAktivasi) {
        super(nama, harga);
        this.kunciAktivasi = kunciAktivasi;
    }

    // Membuat salinan game ini dengan kunci aktivasi contoh
    public KunciGame denganKunciBaru() {
        return new KunciGame(getNama(), getHarga(), "GAME-" + PembuatKode.buatKode());
    }

    public String getKunciAktivasi() {
        return kunciAktivasi;
    }

    @Override
    public String keTeks() {
        if (kunciAktivasi == null) {
            throw new IllegalStateException("Game ini belum punya kunci aktivasi");
        }
        return "GAME|" + getNama() + "|" + getHarga() + "|" + kunciAktivasi;
    }

    @Override
    public String pesanHadiah() {
        return "Game: " + getNama() + "\nKunci aktivasi: " + kunciAktivasi;
    }
}
