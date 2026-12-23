import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                KunciRahasia kunci = KunciRahasia.muatAtauBuat(Path.of("kunci"));
                DatabaseHelper.siapkanDatabase();

                KodeDAO kodeDAO = new KodeDAO();
                LayananKode layanan = new LayananKode(kunci, kodeDAO);
                new MainFrame(layanan, kodeDAO).setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "Aplikasi gagal dibuka.\n\n" + e.getMessage()
                                + "\n\nPastikan MySQL sudah menyala, db.properties benar,"
                                + "\ndan aplikasi dijalankan dari folder proyek.",
                        "Gagal", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
