import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

// HMAC-SHA256 untuk sidik kode dan AES-256-GCM untuk isi hadiah.
// Semua algoritmanya dari library bawaan Java (JCA), tidak ada yang dibuat sendiri.
public class KriptoHelper {
    private static final int PANJANG_NONCE = 12;     // byte, ukuran standar GCM
    private static final int PANJANG_TAG_BIT = 128;  // tag penuh
    private static final SecureRandom ACAK = new SecureRandom();

    private KriptoHelper() {
    }

    public static class HasilEnkripsi {
        public final byte[] nonce;
        public final byte[] data; // ciphertext, 16 byte terakhirnya adalah tag

        public HasilEnkripsi(byte[] nonce, byte[] data) {
            this.nonce = nonce;
            this.data = data;
        }
    }

    // Pakai HMAC, bukan SHA-256 biasa, supaya isi database saja tidak cukup
    // untuk mencocokkan tebakan kode. Kunci HMAC juga harus dimiliki.
    public static String hitungSidik(String kode, SecretKey kunci) throws GeneralSecurityException {
        byte[] hasil = hmac(PembuatKode.rapikan(kode).getBytes(StandardCharsets.UTF_8), kunci);
        return HexFormat.of().formatHex(hasil);
    }

    public static byte[] hmac(byte[] data, SecretKey kunci) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(kunci);
        return mac.doFinal(data);
    }

    public static HasilEnkripsi enkripsi(byte[] data, byte[] dataTambahan, SecretKey kunci)
            throws GeneralSecurityException {
        // Nonce wajib baru setiap enkripsi, tidak boleh dipakai ulang dengan kunci yang sama
        byte[] nonce = new byte[PANJANG_NONCE];
        ACAK.nextBytes(nonce);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, kunci, new GCMParameterSpec(PANJANG_TAG_BIT, nonce));
        cipher.updateAAD(dataTambahan);
        return new HasilEnkripsi(nonce, cipher.doFinal(data));
    }

    // Melempar AEADBadTagException kalau data, nonce, data tambahan, atau kuncinya tidak cocok
    public static byte[] dekripsi(byte[] nonce, byte[] data, byte[] dataTambahan, SecretKey kunci)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, kunci, new GCMParameterSpec(PANJANG_TAG_BIT, nonce));
        cipher.updateAAD(dataTambahan);
        return cipher.doFinal(data);
    }
}
