import java.security.GeneralSecurityException;

// Tes negatif: semua serangan di sini harus ditolak
public class TesSerangan {

    public static void main(String[] args) throws Exception {
        if (!jalankan()) {
            System.exit(1);
        }
    }

    // Mengembalikan true kalau semua cek lulus
    static boolean jalankan() throws Exception {
        TesFungsi.mulai();
        LayananKode layanan = TesFungsi.siapkanLayanan();
        KodeDAO kodeDAO = new KodeDAO();
        Hadiah game = new KunciGame("Game Tes", 150000);
        TesFungsi.cetak("=== TES SERANGAN ===");

        // Kode salah dan kode aneh
        TesFungsi.cek("Kode tebakan", LayananKode.StatusTukar.KODE_SALAH,
                layanan.tukar(PembuatKode.buatKode()).status);
        TesFungsi.cek("Percobaan SQL injection", LayananKode.StatusTukar.KODE_SALAH,
                layanan.tukar("' OR '1'='1").status);

        // Pemakaian ulang (replay)
        LayananKode.HasilBeli beli = layanan.beli(game);
        layanan.tukar(beli.kodeAsli);
        TesFungsi.cek("Kode dipakai dua kali", LayananKode.StatusTukar.SUDAH_DIPAKAI,
                layanan.tukar(beli.kodeAsli).status);

        // Kedaluwarsa
        beli = layanan.beli(game, -1, false);
        TesFungsi.cek("Kode kedaluwarsa", LayananKode.StatusTukar.KEDALUWARSA,
                layanan.tukar(beli.kodeAsli).status);
        kodeDAO.ubahKedaluwarsa(beli.data.getIdKode(), beli.data.getKedaluwarsa() + 999999);
        TesFungsi.cek("Tanggal kedaluwarsa diperpanjang lewat database", LayananKode.StatusTukar.DATA_DIUBAH,
                layanan.tukar(beli.kodeAsli).status);

        // Data terenkripsi diubah satu bit
        beli = layanan.beli(game);
        byte[] rusak = beli.data.getHadiahTerenkripsi().clone();
        rusak[0] ^= 1;
        kodeDAO.rusakHadiah(beli.data.getIdKode(), rusak);
        TesFungsi.cek("Hadiah terenkripsi diubah 1 bit", LayananKode.StatusTukar.DATA_DIUBAH,
                layanan.tukar(beli.kodeAsli).status);

        // Hadiah mahal dipindah ke baris kode murah
        LayananKode.HasilBeli murah = layanan.beli(new SaldoVoucher(50000));
        LayananKode.HasilBeli mahal = layanan.beli(new SaldoVoucher(100000));
        kodeDAO.rusakHadiah(murah.data.getIdKode(), mahal.data.getHadiahTerenkripsi());
        TesFungsi.cek("Hadiah ditukar dengan baris lain", LayananKode.StatusTukar.DATA_DIUBAH,
                layanan.tukar(murah.kodeAsli).status);
        boolean dataTambahanDicek = false;
        try {
            // Nonce ikut dipindah, jadi yang tidak cocok tinggal data tambahannya (AAD)
            KodeHadiah campuran = new KodeHadiah(0, murah.data.getSidikKode(), murah.data.getNamaHadiah(),
                    murah.data.getKedaluwarsa(), mahal.data.getNonce(), mahal.data.getHadiahTerenkripsi(), false);
            layanan.bukaHadiah(campuran);
        } catch (GeneralSecurityException e) {
            dataTambahanDicek = true;
        }
        TesFungsi.cek("Hadiah dan nonce dipindah ke baris lain ditolak", true, dataTambahanDicek);

        // Kode terenkripsi di riwayat
        TesFungsi.cek("Kode terenkripsi dipindah ke baris lain ditolak", true,
                kodeDitolak(layanan, murah.data.getSidikKode(), mahal.kodeTerenkripsi));

        // Kunci salah
        LayananKode layananLain = new LayananKode(KunciRahasia.buatBaru(), kodeDAO);
        beli = layanan.beli(game);
        boolean kunciSalahDitolak = false;
        try {
            layananLain.bukaHadiah(beli.data);
        } catch (GeneralSecurityException e) {
            kunciSalahDitolak = true;
        }
        TesFungsi.cek("Dekripsi dengan kunci AES yang salah ditolak", true, kunciSalahDitolak);
        TesFungsi.cek("Kode di riwayat dibuka dengan kunci yang salah ditolak", true,
                kodeDitolak(layananLain, beli.data.getSidikKode(), beli.kodeTerenkripsi));
        TesFungsi.cek("Tukar dengan kunci HMAC yang salah", LayananKode.StatusTukar.KODE_SALAH,
                layananLain.tukar(beli.kodeAsli).status);

        // Struk palsu
        Struk struk = beli.struk;
        TesFungsi.cek("Harga di struk diubah", false,
                layanan.periksaStruk(struk.getIsi().replace("Rp150000", "Rp1000"), struk.getTandaTangan()));
        TesFungsi.cek("Struk diperiksa dengan kunci publik lain", false,
                layananLain.periksaStruk(struk.getIsi(), struk.getTandaTangan()));
        TesFungsi.cek("Tanda tangan asal-asalan", false, layanan.periksaStruk(struk.getIsi(), "bukan-ttd!"));

        return TesFungsi.selesai("TesSerangan");
    }

    private static boolean kodeDitolak(LayananKode layanan, String sidik, KriptoHelper.HasilEnkripsi kode) {
        try {
            layanan.bukaKode(sidik, kode);
            return false;
        } catch (GeneralSecurityException e) {
            return true;
        }
    }
}
