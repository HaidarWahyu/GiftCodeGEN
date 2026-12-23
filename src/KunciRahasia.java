import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

// Menyimpan semua kunci. Setiap fungsi punya kunci sendiri, tidak dipakai bergantian.
public class KunciRahasia {
    private static final String FILE_HMAC = "hmac.key";
    private static final String FILE_AES = "aes.key";
    private static final String FILE_KODE = "kode.key";
    private static final String FILE_PRIVAT = "struk_privat.key";
    private static final String FILE_PUBLIK = "struk_publik.key";

    private final SecretKey kunciHmac;
    private final SecretKey kunciAes;
    private final SecretKey kunciKode;
    private final PrivateKey kunciPrivat;
    private final PublicKey kunciPublik;

    private KunciRahasia(SecretKey kunciHmac, SecretKey kunciAes, SecretKey kunciKode,
                         PrivateKey kunciPrivat, PublicKey kunciPublik) {
        this.kunciHmac = kunciHmac;
        this.kunciAes = kunciAes;
        this.kunciKode = kunciKode;
        this.kunciPrivat = kunciPrivat;
        this.kunciPublik = kunciPublik;
    }

    // Membuat satu set kunci acak baru (belum disimpan ke file)
    public static KunciRahasia buatBaru() throws GeneralSecurityException {
        KeyGenerator pembuatHmac = KeyGenerator.getInstance("HmacSHA256");
        pembuatHmac.init(256);
        KeyGenerator pembuatAes = KeyGenerator.getInstance("AES");
        pembuatAes.init(256);
        KeyPair pasangan = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        return new KunciRahasia(pembuatHmac.generateKey(), pembuatAes.generateKey(),
                pembuatAes.generateKey(), pasangan.getPrivate(), pasangan.getPublic());
    }

    // Dipanggil saat aplikasi dibuka: pakai kunci lama, atau buat jika belum ada sama sekali
    public static KunciRahasia muatAtauBuat(Path folder) throws IOException, GeneralSecurityException {
        int jumlahAda = 0;
        String[] semuaFile = {FILE_HMAC, FILE_AES, FILE_PRIVAT, FILE_PUBLIK};
        for (String nama : semuaFile) {
            if (Files.exists(folder.resolve(nama))) {
                jumlahAda++;
            }
        }
        if (jumlahAda == 0) {
            KunciRahasia baru = buatBaru();
            baru.simpan(folder);
            return baru;
        }
        // Jangan diam-diam membuat kunci baru, nanti semua kode lama tidak bisa ditukar
        if (jumlahAda < semuaFile.length) {
            throw new IOException("File kunci di folder " + folder + " tidak lengkap.");
        }
        // Folder kunci dari versi sebelumnya belum punya kunci untuk mengenkripsi kode
        if (!Files.exists(folder.resolve(FILE_KODE))) {
            tulisFile(folder.resolve(FILE_KODE), buatBaru().kunciKode.getEncoded());
        }
        return muat(folder);
    }

    private static KunciRahasia muat(Path folder) throws IOException, GeneralSecurityException {
        KeyFactory pabrik = KeyFactory.getInstance("Ed25519");
        return new KunciRahasia(
                new SecretKeySpec(bacaFile(folder.resolve(FILE_HMAC)), "HmacSHA256"),
                new SecretKeySpec(bacaFile(folder.resolve(FILE_AES)), "AES"),
                new SecretKeySpec(bacaFile(folder.resolve(FILE_KODE)), "AES"),
                pabrik.generatePrivate(new PKCS8EncodedKeySpec(bacaFile(folder.resolve(FILE_PRIVAT)))),
                pabrik.generatePublic(new X509EncodedKeySpec(bacaFile(folder.resolve(FILE_PUBLIK)))));
    }

    private void simpan(Path folder) throws IOException {
        Files.createDirectories(folder);
        tulisFile(folder.resolve(FILE_HMAC), kunciHmac.getEncoded());
        tulisFile(folder.resolve(FILE_AES), kunciAes.getEncoded());
        tulisFile(folder.resolve(FILE_KODE), kunciKode.getEncoded());
        tulisFile(folder.resolve(FILE_PRIVAT), kunciPrivat.getEncoded());
        tulisFile(folder.resolve(FILE_PUBLIK), kunciPublik.getEncoded());
    }

    private static byte[] bacaFile(Path file) throws IOException {
        try {
            return Base64.getDecoder().decode(Files.readString(file, StandardCharsets.US_ASCII).trim());
        } catch (IllegalArgumentException e) {
            throw new IOException("Isi file kunci rusak: " + file, e);
        }
    }

    private static void tulisFile(Path file, byte[] isi) throws IOException {
        Files.writeString(file, Base64.getEncoder().encodeToString(isi), StandardCharsets.US_ASCII);
    }

    public SecretKey getKunciHmac() {
        return kunciHmac;
    }

    public SecretKey getKunciAes() {
        return kunciAes;
    }

    // Khusus mengenkripsi kode, terpisah dari kunci AES untuk hadiah
    public SecretKey getKunciKode() {
        return kunciKode;
    }

    public PrivateKey getKunciPrivat() {
        return kunciPrivat;
    }

    public PublicKey getKunciPublik() {
        return kunciPublik;
    }
}
