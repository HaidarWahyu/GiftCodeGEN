import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.HexFormat;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// Memperlihatkan cara kerja kriptografinya dan mencoba beberapa serangan.
// Hasil di tabel diambil dari kejadian sebenarnya, bukan teks yang sudah ditentukan.
public class PanelSimulasi extends JPanel {
    private final LayananKode layanan;
    private final KodeDAO kodeDAO;
    private final JTextArea areaLangkah = MainFrame.buatAreaTeks();
    private final JTextArea areaAlasan = MainFrame.buatAreaTeks();
    private final DefaultTableModel modelTabel = new DefaultTableModel(new Object[]{"Serangan", "Hasil"}, 0) {
        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    };
    private final JPanel panelTombol = new JPanel(new GridLayout(0, 2, 8, 8));

    // Satu percobaan serangan, boleh melempar exception
    private interface Serangan {
        void jalankan() throws Exception;
    }

    public PanelSimulasi(LayananKode layanan, KodeDAO kodeDAO) {
        this.layanan = layanan;
        this.kodeDAO = kodeDAO;
        setLayout(new GridLayout(1, 2, 14, 0));
        setBackground(MainFrame.LATAR);
        setBorder(new EmptyBorder(14, 14, 14, 14));
        add(MainFrame.buatKartu("1. Lihat setiap langkah", buatPanelLangkah()));
        add(MainFrame.buatKartu("2. Coba serangan", buatPanelSerangan()));
    }

    private JPanel buatPanelLangkah() {
        JButton btn = MainFrame.buatTombol("Buat kode contoh", MainFrame.BIRU);
        btn.addActionListener(e -> tampilkanLangkah());
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.add(btn, BorderLayout.NORTH);
        panel.add(new JScrollPane(areaLangkah), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buatPanelSerangan() {
        panelTombol.setOpaque(false);
        tambahTombol("Kode salah", this::seranganKodeSalah);
        tambahTombol("Kode dipakai dua kali", this::seranganPakaiDuaKali);
        tambahTombol("Ubah data di database", this::seranganUbahData);
        tambahTombol("Struk palsu", this::seranganStrukPalsu);

        JTable tabel = new JTable(modelTabel);
        tabel.setFont(MainFrame.FONT_BIASA);
        tabel.setRowHeight(26);
        tabel.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object nilai, boolean dipilih,
                                                           boolean fokus, int baris, int kolom) {
                Component c = super.getTableCellRendererComponent(t, nilai, dipilih, fokus, baris, kolom);
                c.setForeground("DIBLOKIR".equals(nilai) ? MainFrame.HIJAU : MainFrame.MERAH);
                return c;
            }
        });

        areaAlasan.setWrapStyleWord(true);
        JPanel hasil = new JPanel(new GridLayout(2, 1, 0, 10));
        hasil.setOpaque(false);
        hasil.add(new JScrollPane(tabel));
        hasil.add(new JScrollPane(areaAlasan));

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.add(panelTombol, BorderLayout.NORTH);
        panel.add(hasil, BorderLayout.CENTER);
        return panel;
    }

    private void tambahTombol(String teks, Serangan serangan) {
        JButton btn = MainFrame.buatTombol(teks, MainFrame.BIRU_GELAP);
        btn.addActionListener(e -> jalankan(serangan));
        panelTombol.add(btn);
    }

    private void jalankan(Serangan serangan) {
        try {
            serangan.jalankan();
        } catch (Exception e) {
            MainFrame.tampilkanError(this, e);
        }
    }

    private void tampilkanHasil(String nama, boolean diblokir, String alasan) {
        modelTabel.insertRow(0, new Object[]{nama, diblokir ? "DIBLOKIR" : "LOLOS"});
        areaAlasan.setText(nama + "\n\n" + alasan);
        areaAlasan.setCaretPosition(0);
    }

    private void tampilkanLangkah() {
        try {
            LayananKode.HasilBeli beli = layanan.beliContoh(contohGame());
            Hadiah asli = layanan.bukaHadiah(beli.data);
            HexFormat hex = HexFormat.of();
            areaLangkah.setText(
                    "LANGKAH 1 - Kode acak (SecureRandom, 80 bit)\n" + beli.kodeAsli
                    + "\nTidak pernah disimpan sebagai teks biasa."
                    + "\n\nLANGKAH 2 - Sidik kode (HMAC-SHA256)\n" + beli.data.getSidikKode()
                    + "\nDisimpan di database untuk mencari kode saat ditukar."
                    + "\nKode terenkripsi (AES-256-GCM), untuk tab Riwayat:\n"
                    + hex.formatHex(beli.kodeTerenkripsi.data)
                    + "\n\nLANGKAH 3 - Hadiah dienkripsi (AES-256-GCM)"
                    + "\nIsi asli   : " + asli.keTeks()
                    + "\nNonce      : " + hex.formatHex(beli.data.getNonce())
                    + "\nTerenkripsi: " + hex.formatHex(beli.data.getHadiahTerenkripsi())
                    + "\n(16 byte terakhir adalah tag pemeriksa keaslian)"
                    + "\n\nLANGKAH 4 - Struk ditandatangani (Ed25519)\n" + beli.struk.getIsi()
                    + "\nTanda tangan: " + beli.struk.getTandaTangan()
                    + "\nDiperiksa dengan kunci publik: "
                    + (layanan.periksaStruk(beli.struk.getIsi(), beli.struk.getTandaTangan()) ? "ASLI" : "PALSU"));
            areaLangkah.setCaretPosition(0);
        } catch (Exception e) {
            MainFrame.tampilkanError(this, e);
        }
    }

    private Hadiah contohGame() {
        return Hadiah.daftarJualan().get(0);
    }

    private void seranganKodeSalah() throws Exception {
        String tebakan = PembuatKode.buatKode();
        LayananKode.HasilTukar hasil = layanan.tukar(tebakan);
        tampilkanHasil("Kode salah", hasil.status == LayananKode.StatusTukar.KODE_SALAH,
                "Penyerang menebak kode " + tebakan + ".\n"
                + "Jawaban aplikasi: " + hasil.getPesan() + "\n\n"
                + "Sidik HMAC dari tebakan itu tidak ada di database. "
                + "Kode punya 80 bit acak, jadi menebak satu per satu tidak masuk akal.");
    }

    private void seranganPakaiDuaKali() throws Exception {
        LayananKode.HasilBeli beli = layanan.beliContoh(contohGame());
        LayananKode.HasilTukar pertama = layanan.tukar(beli.kodeAsli);
        LayananKode.HasilTukar kedua = layanan.tukar(beli.kodeAsli);
        tampilkanHasil("Kode dipakai dua kali",
                pertama.status == LayananKode.StatusTukar.BERHASIL
                        && kedua.status == LayananKode.StatusTukar.SUDAH_DIPAKAI,
                "Kode " + beli.kodeAsli + " ditukar dua kali.\n"
                + "Pertama: " + pertama.getPesan() + "\n"
                + "Kedua: " + kedua.getPesan() + "\n\n"
                + "Setelah penukaran pertama, status kode di database menjadi SUDAH_DIPAKAI.");
    }

    private void seranganUbahData() throws Exception {
        LayananKode.HasilBeli beli = layanan.beliContoh(contohGame());
        byte[] rusak = beli.data.getHadiahTerenkripsi().clone();
        rusak[0] ^= 1; // cukup satu bit
        kodeDAO.rusakHadiah(beli.data.getIdKode(), rusak);
        LayananKode.HasilTukar hasil = layanan.tukar(beli.kodeAsli);
        tampilkanHasil("Ubah data di database", hasil.status == LayananKode.StatusTukar.DATA_DIUBAH,
                "Satu bit hadiah terenkripsi diubah langsung di database, lalu kodenya ditukar.\n"
                + "Jawaban aplikasi: " + hasil.getPesan() + "\n\n"
                + "Tag AES-GCM tidak cocok lagi dengan datanya, jadi dekripsi ditolak.");
    }

    private void seranganStrukPalsu() throws Exception {
        Struk struk = layanan.beliContoh(contohGame()).struk;
        String hargaAsli = struk.ambil("Harga");
        String isiPalsu = struk.getIsi().replace(hargaAsli, "Rp1000");
        boolean asliDiterima = layanan.periksaStruk(struk.getIsi(), struk.getTandaTangan());
        boolean palsuDiterima = layanan.periksaStruk(isiPalsu, struk.getTandaTangan());
        tampilkanHasil("Struk palsu", asliDiterima && !palsuDiterima,
                "Harga di struk diubah dari " + hargaAsli + " menjadi Rp1000, tanda tangannya tetap.\n"
                + "Struk asli : " + (asliDiterima ? "ASLI" : "PALSU") + "\n"
                + "Struk ubahan: " + (palsuDiterima ? "ASLI" : "PALSU") + "\n\n"
                + "Tanda tangan Ed25519 hanya cocok untuk isi yang asli. "
                + "Membuat tanda tangan baru butuh kunci privat toko.");
    }
}
