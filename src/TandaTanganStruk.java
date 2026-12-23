import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.util.Base64;

// Tanda tangan digital Ed25519: ditandatangani kunci privat, diperiksa dengan kunci publik
public class TandaTanganStruk {

    private TandaTanganStruk() {
    }

    public static String tandaTangani(String isi, PrivateKey kunciPrivat) throws GeneralSecurityException {
        return Base64.getEncoder().encodeToString(
                tandaTangani(isi.getBytes(StandardCharsets.UTF_8), kunciPrivat));
    }

    public static byte[] tandaTangani(byte[] data, PrivateKey kunciPrivat) throws GeneralSecurityException {
        Signature ttd = Signature.getInstance("Ed25519");
        ttd.initSign(kunciPrivat);
        ttd.update(data);
        return ttd.sign();
    }

    public static boolean periksa(String isi, String tandaTangan, PublicKey kunciPublik)
            throws GeneralSecurityException {
        try {
            return periksa(isi.getBytes(StandardCharsets.UTF_8),
                    Base64.getDecoder().decode(tandaTangan), kunciPublik);
        } catch (IllegalArgumentException | SignatureException e) {
            return false; // bentuk tanda tangannya saja sudah salah
        }
    }

    public static boolean periksa(byte[] data, byte[] tandaTangan, PublicKey kunciPublik)
            throws GeneralSecurityException {
        Signature ttd = Signature.getInstance("Ed25519");
        ttd.initVerify(kunciPublik);
        ttd.update(data);
        return ttd.verify(tandaTangan);
    }
}
