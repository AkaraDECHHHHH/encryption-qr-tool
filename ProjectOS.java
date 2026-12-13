import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point ของแอป
 *
 * โครงสร้าง:
 *   ProjectOS     - จุดเริ่มโปรแกรม
 *   MainFrame     - UI (Swing)
 *   CipherService - Logic เข้ารหัส/ถอดรหัส
 *   QrCodeService - Network เรียก QR API
 */
public class ProjectOS {

    public static void main(String[] args) {
        // Swing ต้องสร้าง/แก้ไข UI บน Event Dispatch Thread เท่านั้น
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // ใช้ look and feel เริ่มต้นแทน
            }
            new MainFrame().setVisible(true);
        });
    }
}
