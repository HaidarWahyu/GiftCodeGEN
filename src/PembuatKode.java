import java.security.SecureRandom;
import java.util.Locale;

public class PembuatKode {
    // 32 karakter, tanpa I, O, 0, 1 supaya tidak salah baca.
    // 32 pilihan = 5 bit, jadi 16 karakter = 80 bit acak.
    private static final String HURUF = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int PANJANG = 16;

    // SecureRandom, bukan Random, karena hasil Random bisa ditebak
    private static final SecureRandom ACAK = new SecureRandom();

    private PembuatKode() {
    }

    // Contoh hasil: K7QM-2XRA-9PBT-WE4H
    public static String buatKode() {
        StringBuilder kode = new StringBuilder();
        for (int i = 0; i < PANJANG; i++) {
            if (i > 0 && i % 4 == 0) {
                kode.append('-');
            }
            kode.append(HURUF.charAt(ACAK.nextInt(HURUF.length())));
        }
        return kode.toString();
    }

    // "k7qm 2xra..." dan "K7QM-2XRA..." dianggap kode yang sama
    public static String rapikan(String kode) {
        return kode.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }
}
