import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

public class MainFrame extends JFrame {
    // Warna dan font yang dipakai bersama semua panel
    static final Color BIRU_GELAP = new Color(0x1E, 0x29, 0x3B);
    static final Color BIRU = new Color(0x25, 0x63, 0xEB);
    static final Color HIJAU = new Color(0x15, 0x80, 0x3D);
    static final Color MERAH = new Color(0xB9, 0x1C, 0x1C);
    static final Color LATAR = new Color(0xF1, 0xF5, 0xF9);
    static final Color GARIS = new Color(0xCB, 0xD5, 0xE1);
    static final Font FONT_JUDUL = new Font("SansSerif", Font.BOLD, 15);
    static final Font FONT_BIASA = new Font("SansSerif", Font.PLAIN, 13);
    static final Font FONT_KODE = new Font("Monospaced", Font.PLAIN, 13);

    public MainFrame(LayananKode layanan, KodeDAO kodeDAO) {
        setTitle("Toko Kode Hadiah - Demo Kriptografi");
        setSize(1080, 720);
        setMinimumSize(new Dimension(940, 620));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tab = new JTabbedPane();
        tab.setFont(FONT_BIASA.deriveFont(Font.BOLD));
        tab.addTab("  Toko  ", new PanelToko(layanan));
        PanelTukar panelTukar = new PanelTukar(layanan);
        PanelRiwayat panelRiwayat = new PanelRiwayat(layanan);
        tab.addTab("  Tukar  ", panelTukar);
        tab.addTab("  Riwayat  ", panelRiwayat);
        tab.addTab("  Simulasi  ", new PanelSimulasi(layanan, kodeDAO));

        // Isi tab diperbarui setiap kali tabnya dibuka
        tab.addChangeListener(e -> {
            if (tab.getSelectedComponent() == panelRiwayat) {
                panelRiwayat.muatUlang();
            } else if (tab.getSelectedComponent() == panelTukar) {
                panelTukar.muatSaldo();
            }
        });

        JPanel isi = new JPanel(new BorderLayout());
        isi.add(buatHeader(), BorderLayout.NORTH);
        isi.add(tab, BorderLayout.CENTER);
        setContentPane(isi);
    }

    private JPanel buatHeader() {
        JLabel judul = new JLabel("TOKO KODE HADIAH");
        judul.setFont(new Font("SansSerif", Font.BOLD, 19));
        judul.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Simulasi HMAC-SHA256, AES-256-GCM, dan Ed25519. Bukan toko resmi, pembayaran dan kunci game hanya contoh.");
        sub.setFont(FONT_BIASA);
        sub.setForeground(GARIS);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(BIRU_GELAP);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        header.add(judul);
        header.add(Box.createVerticalStrut(3));
        header.add(sub);
        return header;
    }

    // ===== Pembantu tampilan untuk panel lain =====

    static JButton buatTombol(String teks, Color warna) {
        JButton tombol = new JButton(teks);
        tombol.setFont(FONT_BIASA.deriveFont(Font.BOLD));
        tombol.setBackground(warna);
        tombol.setForeground(Color.WHITE);
        tombol.setOpaque(true);
        tombol.setFocusPainted(false);
        tombol.setBorder(new EmptyBorder(9, 16, 9, 16));
        return tombol;
    }

    static JTextArea buatAreaTeks() {
        JTextArea area = new JTextArea();
        area.setFont(FONT_KODE);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setBorder(new EmptyBorder(8, 8, 8, 8));
        return area;
    }

    static JPanel buatKartu(String judul, Component isi) {
        JLabel label = new JLabel(judul);
        label.setFont(FONT_JUDUL);
        JPanel kartu = new JPanel(new BorderLayout(0, 10));
        kartu.setBackground(Color.WHITE);
        kartu.setBorder(new CompoundBorder(new LineBorder(GARIS), new EmptyBorder(14, 16, 14, 16)));
        kartu.add(label, BorderLayout.NORTH);
        kartu.add(isi, BorderLayout.CENTER);
        return kartu;
    }

    static void tampilkanError(Component induk, Exception e) {
        e.printStackTrace();
        JOptionPane.showMessageDialog(induk, "Terjadi kesalahan:\n" + e.getMessage(),
                "Gagal", JOptionPane.ERROR_MESSAGE);
    }
}
