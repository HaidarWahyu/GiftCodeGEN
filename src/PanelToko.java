import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;

public class PanelToko extends JPanel {
    private final LayananKode layanan;
    private final JList<Hadiah> daftar;
    private final JTextField txtKode = new JTextField();
    private final JTextArea areaStruk = MainFrame.buatAreaTeks();
    private final JButton btnSalin = MainFrame.buatTombol("Salin kode", MainFrame.BIRU_GELAP);

    public PanelToko(LayananKode layanan) {
        this.layanan = layanan;
        setLayout(new GridLayout(1, 2, 14, 0));
        setBackground(MainFrame.LATAR);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        daftar = new JList<>(Hadiah.daftarJualan().toArray(new Hadiah[0]));
        daftar.setFont(MainFrame.FONT_BIASA);
        daftar.setFixedCellHeight(38);
        daftar.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        daftar.setSelectedIndex(0);

        JButton btnBeli = MainFrame.buatTombol("Beli (simulasi)", MainFrame.BIRU);
        btnBeli.addActionListener(e -> prosesBeli());

        JPanel kiri = new JPanel(new BorderLayout(0, 10));
        kiri.setOpaque(false);
        kiri.add(new JScrollPane(daftar), BorderLayout.CENTER);
        kiri.add(btnBeli, BorderLayout.SOUTH);

        add(MainFrame.buatKartu("Pilih hadiah", kiri));
        add(MainFrame.buatKartu("Hasil pembelian", buatPanelHasil()));
    }

    private JPanel buatPanelHasil() {
        txtKode.setEditable(false);
        txtKode.setHorizontalAlignment(JTextField.CENTER);
        txtKode.setFont(MainFrame.FONT_KODE.deriveFont(Font.BOLD, 20f));

        btnSalin.setEnabled(false);
        btnSalin.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(txtKode.getText()), null));

        JLabel catatan = new JLabel("Kode dan struk ini bisa dilihat lagi di tab Riwayat.");
        catatan.setFont(MainFrame.FONT_BIASA);
        JPanel baris = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        baris.setOpaque(false);
        baris.add(btnSalin);

        JPanel atas = new JPanel(new BorderLayout(0, 8));
        atas.setOpaque(false);
        atas.add(txtKode, BorderLayout.NORTH);
        atas.add(catatan, BorderLayout.CENTER);
        atas.add(baris, BorderLayout.SOUTH);

        JPanel hasil = new JPanel(new BorderLayout(0, 12));
        hasil.setOpaque(false);
        hasil.add(atas, BorderLayout.NORTH);
        hasil.add(new JScrollPane(areaStruk), BorderLayout.CENTER);
        return hasil;
    }

    private void prosesBeli() {
        try {
            LayananKode.HasilBeli hasil = layanan.beli(daftar.getSelectedValue());
            txtKode.setText(hasil.kodeAsli);
            btnSalin.setEnabled(true);
            areaStruk.setText("STRUK PEMBELIAN\n\n" + hasil.struk.getIsi()
                    + "\n\nTanda tangan Ed25519:\n" + hasil.struk.getTandaTangan());
            areaStruk.setCaretPosition(0);
        } catch (Exception e) {
            MainFrame.tampilkanError(this, e);
        }
    }
}
