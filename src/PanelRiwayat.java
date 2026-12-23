import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

// Daftar semua pembelian dan penukaran. Pilih satu baris untuk melihat detailnya.
public class PanelRiwayat extends JPanel {
    private static final String SEMUA = "Semua pembelian";

    private final LayananKode layanan;
    private final List<Riwayat> daftar = new ArrayList<>(); // urutannya sama dengan baris tabel
    private final JComboBox<String> cmbFilter = new JComboBox<>(
            new String[]{SEMUA, "Sudah ditukar", "Belum ditukar", "Kedaluwarsa"});
    private final DefaultTableModel modelTabel = new DefaultTableModel(
            new Object[]{"Waktu beli", "Hadiah", "Harga", "Status", "Waktu tukar"}, 0) {
        @Override
        public boolean isCellEditable(int baris, int kolom) {
            return false;
        }
    };
    private final JTable tabel = new JTable(modelTabel);
    private final JTextArea areaDetail = MainFrame.buatAreaTeks();
    private final JButton btnTampilkan = MainFrame.buatTombol("Tampilkan kode", MainFrame.BIRU);
    private final JButton btnSalin = MainFrame.buatTombol("Salin kode", MainFrame.BIRU_GELAP);

    public PanelRiwayat(LayananKode layanan) {
        this.layanan = layanan;
        setLayout(new GridLayout(2, 1, 0, 14));
        setBackground(MainFrame.LATAR);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        cmbFilter.setFont(MainFrame.FONT_BIASA);
        cmbFilter.addActionListener(e -> muatUlang());

        tabel.setFont(MainFrame.FONT_BIASA);
        tabel.setRowHeight(26);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                tampilkanDetail(false);
            }
        });

        JPanel atas = new JPanel(new BorderLayout(0, 10));
        atas.setOpaque(false);
        atas.add(cmbFilter, BorderLayout.NORTH);
        atas.add(new JScrollPane(tabel), BorderLayout.CENTER);

        btnTampilkan.addActionListener(e -> tampilkanDetail(true));
        btnSalin.addActionListener(e -> salinKode());
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tombol.setOpaque(false);
        tombol.add(btnTampilkan);
        tombol.add(btnSalin);

        JPanel bawah = new JPanel(new BorderLayout(0, 10));
        bawah.setOpaque(false);
        bawah.add(tombol, BorderLayout.NORTH);
        bawah.add(new JScrollPane(areaDetail), BorderLayout.CENTER);

        add(MainFrame.buatKartu("Riwayat pembelian dan penukaran", atas));
        add(MainFrame.buatKartu("Detail", bawah));
        tampilkanDetail(false);
    }

    public void muatUlang() {
        try {
            String filter = (String) cmbFilter.getSelectedItem();
            List<Riwayat> semua = layanan.ambilRiwayat();
            modelTabel.setRowCount(0);
            daftar.clear();
            for (Riwayat r : semua) {
                if (SEMUA.equals(filter) || r.getStatus().equals(filter)) {
                    daftar.add(r);
                    modelTabel.addRow(new Object[]{
                            r.getStruk().ambil("Waktu"), r.getData().getNamaHadiah(),
                            r.getStruk().ambil("Harga"), r.getStatus(),
                            r.getWaktuTukar() == null ? "-" : r.getWaktuTukar()});
                }
            }
            if (!daftar.isEmpty()) {
                tabel.setRowSelectionInterval(0, 0);
            }
        } catch (Exception e) {
            MainFrame.tampilkanError(this, e);
        }
    }

    private Riwayat yangDipilih() {
        int baris = tabel.getSelectedRow();
        return baris >= 0 && baris < daftar.size() ? daftar.get(baris) : null;
    }

    private void tampilkanDetail(boolean bukaKode) {
        Riwayat r = yangDipilih();
        boolean adaKode = r != null && r.getKodeTerenkripsi() != null;
        btnTampilkan.setEnabled(adaKode);
        btnSalin.setEnabled(adaKode);
        if (r == null) {
            areaDetail.setText("Belum ada pembelian yang dipilih.");
            return;
        }

        String kode;
        if (!adaKode) {
            kode = "tidak tersedia (dibeli dengan versi aplikasi lama)";
        } else if (bukaKode) {
            kode = teksKode(r);
        } else {
            kode = "****-****-****-****";
        }
        areaDetail.setText("Kode     : " + kode
                + "\nStatus   : " + r.getStatus()
                + "\nBerlaku  : sampai " + LocalDateTime.ofInstant(
                        Instant.ofEpochSecond(r.getData().getKedaluwarsa()), ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                + "\nDitukar  : " + (r.getWaktuTukar() == null ? "-" : r.getWaktuTukar())
                + "\n\nHADIAH\n" + teksHadiah(r)
                + "\n\nSTRUK (" + periksaStruk(r.getStruk()) + ")\n" + r.getStruk().getIsi()
                + "\n\nTanda tangan Ed25519:\n" + r.getStruk().getTandaTangan());
        areaDetail.setCaretPosition(0);
    }

    private String teksKode(Riwayat r) {
        try {
            return layanan.bukaKode(r.getData().getSidikKode(), r.getKodeTerenkripsi());
        } catch (GeneralSecurityException e) {
            return "tidak bisa dibuka, data diubah atau kuncinya berbeda";
        }
    }

    // Isi hadiah baru boleh dilihat setelah kodenya ditukar
    private String teksHadiah(Riwayat r) {
        if (!r.getData().isSudahDipakai()) {
            return "Belum bisa dilihat, tukar kodenya dulu.";
        }
        try {
            return layanan.bukaHadiah(r.getData()).pesanHadiah();
        } catch (GeneralSecurityException e) {
            return "Tidak bisa dibuka, data diubah atau kuncinya berbeda.";
        }
    }

    private String periksaStruk(Struk struk) {
        try {
            return layanan.periksaStruk(struk.getIsi(), struk.getTandaTangan())
                    ? "tanda tangan ASLI" : "tanda tangan TIDAK COCOK";
        } catch (GeneralSecurityException e) {
            return "tanda tangan tidak bisa diperiksa";
        }
    }

    private void salinKode() {
        Riwayat r = yangDipilih();
        try {
            String kode = layanan.bukaKode(r.getData().getSidikKode(), r.getKodeTerenkripsi());
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(kode), null);
        } catch (GeneralSecurityException e) {
            MainFrame.tampilkanError(this, e);
        }
    }
}
