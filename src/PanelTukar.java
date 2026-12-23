import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

public class PanelTukar extends JPanel {
    private final LayananKode layanan;
    private final JTextField txtKode = new JTextField();
    private final JLabel lblStatus = new JLabel(" ");
    private final JLabel lblSaldo = new JLabel("Saldo: Rp0");
    private final JTextArea areaHadiah = MainFrame.buatAreaTeks();

    public PanelTukar(LayananKode layanan) {
        this.layanan = layanan;
        setLayout(new BorderLayout());
        setBackground(MainFrame.LATAR);
        setBorder(new EmptyBorder(14, 14, 14, 14));

        txtKode.setFont(MainFrame.FONT_KODE.deriveFont(Font.BOLD, 20f));
        txtKode.setHorizontalAlignment(JTextField.CENTER);
        txtKode.addActionListener(e -> prosesTukar());

        JButton btnTukar = MainFrame.buatTombol("Tukar", MainFrame.BIRU);
        btnTukar.addActionListener(e -> prosesTukar());

        lblStatus.setFont(MainFrame.FONT_JUDUL);
        lblSaldo.setFont(MainFrame.FONT_BIASA.deriveFont(Font.BOLD));

        JPanel baris = new JPanel(new BorderLayout(10, 0));
        baris.setOpaque(false);
        baris.add(txtKode, BorderLayout.CENTER);
        baris.add(btnTukar, BorderLayout.EAST);

        JPanel atas = new JPanel(new BorderLayout(0, 12));
        atas.setOpaque(false);
        atas.add(baris, BorderLayout.NORTH);
        atas.add(lblStatus, BorderLayout.CENTER);

        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.setOpaque(false);
        isi.add(atas, BorderLayout.NORTH);
        isi.add(new JScrollPane(areaHadiah), BorderLayout.CENTER);
        isi.add(lblSaldo, BorderLayout.SOUTH);
        add(MainFrame.buatKartu("Masukkan kode hadiah", isi));
    }

    private void prosesTukar() {
        if (txtKode.getText().isBlank()) {
            return;
        }
        try {
            LayananKode.HasilTukar hasil = layanan.tukar(txtKode.getText());
            boolean berhasil = hasil.status == LayananKode.StatusTukar.BERHASIL;
            lblStatus.setText(hasil.getPesan());
            lblStatus.setForeground(berhasil ? MainFrame.HIJAU : MainFrame.MERAH);
            areaHadiah.setText(berhasil ? hasil.hadiah.pesanHadiah() : "");
            muatSaldo();
        } catch (Exception e) {
            MainFrame.tampilkanError(this, e);
        }
    }

    public void muatSaldo() {
        try {
            lblSaldo.setText("Saldo: Rp" + layanan.hitungSaldo());
        } catch (Exception e) {
            MainFrame.tampilkanError(this, e);
        }
    }
}
