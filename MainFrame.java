import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutionException;

/**
 * UI layer: หน้าต่างหลักของแอป รับ input, เรียก CipherService / QrCodeService แล้วแสดงผล
 * ไม่มีสูตรเข้ารหัสหรือโค้ดเครือข่ายอยู่ในคลาสนี้
 */
public class MainFrame extends JFrame {

    private static final int QR_SIZE = 300;

    private final CipherService cipher = new CipherService();
    private final QrCodeService qrService = new QrCodeService();

    private final JTextArea inputArea = createTextArea(true);
    private final JTextArea outputArea = createTextArea(false);
    private final JButton encryptBtn = new JButton("เข้ารหัส (Encrypt)");
    private final JButton decryptBtn = new JButton("ถอดรหัส (Decrypt)");
    private final JButton copyBtn = new JButton("คัดลอกผลลัพธ์");
    private final JButton clearBtn = new JButton("ล้างข้อมูล");
    private final JButton saveQrBtn = new JButton("Save QR Code");
    private final JLabel qrLabel = new JLabel("QR Code จะแสดงที่นี่หลังกดเข้ารหัส", SwingConstants.CENTER);
    private final JLabel statusLabel = new JLabel("พร้อมใช้งาน");

    /** ภาพ QR ล่าสุดที่แสดงอยู่ (ใช้ตอนบันทึกไฟล์) */
    private BufferedImage currentQr;

    public MainFrame() {
        super("ProjectOS - Encryption & QR Code Tool");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(12, 12, 6, 12));

        add(buildTextPanel(), BorderLayout.CENTER);
        add(buildQrPanel(), BorderLayout.EAST);
        add(buildStatusBar(), BorderLayout.SOUTH);

        bindActions();
        saveQrBtn.setEnabled(false);

        setMinimumSize(new Dimension(820, 520));
        pack();
        setLocationRelativeTo(null);
    }

    // ---------------------------------------------------------------- สร้างหน้าจอ

    /** ฝั่งซ้าย: ช่องกรอกข้อความ, ปุ่มสั่งงาน, ช่องแสดงผลลัพธ์ */
    private JPanel buildTextPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        JScrollPane inputScroll = new JScrollPane(inputArea);
        inputScroll.setBorder(titled("ข้อความต้นฉบับ / รหัสที่ต้องการถอด"));

        JScrollPane outputScroll = new JScrollPane(outputArea);
        outputScroll.setBorder(titled("ผลลัพธ์"));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(encryptBtn);
        buttons.add(decryptBtn);
        buttons.add(copyBtn);
        buttons.add(clearBtn);

        JPanel center = new JPanel(new GridLayout(2, 1, 0, 8));
        center.add(inputScroll);
        center.add(outputScroll);

        panel.add(center, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    /** ฝั่งขวา: รูป QR Code และปุ่มบันทึก */
    private JPanel buildQrPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(titled("QR Code"));

        qrLabel.setPreferredSize(new Dimension(QR_SIZE + 20, QR_SIZE + 20));
        qrLabel.setHorizontalTextPosition(SwingConstants.CENTER);

        panel.add(qrLabel, BorderLayout.CENTER);
        panel.add(saveQrBtn, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(new EmptyBorder(4, 2, 0, 2));
        bar.add(statusLabel, BorderLayout.WEST);
        return bar;
    }

    // ---------------------------------------------------------------- ผูกปุ่มกับเหตุการณ์

    private void bindActions() {
        encryptBtn.addActionListener(e -> onEncrypt());
        decryptBtn.addActionListener(e -> onDecrypt());
        copyBtn.addActionListener(e -> onCopy());
        clearBtn.addActionListener(e -> onClear());
        saveQrBtn.addActionListener(e -> onSaveQr());
    }

    /** เข้ารหัสข้อความ แสดงผล แล้วสร้าง QR Code ของข้อความที่เข้ารหัสแล้ว */
    private void onEncrypt() {
        try {
            String encrypted = cipher.encrypt(inputArea.getText());
            outputArea.setText(encrypted);
            setStatus("เข้ารหัสสำเร็จ กำลังสร้าง QR Code...");
            generateQrAsync(encrypted);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    /** ถอดรหัสข้อความ ถ้าข้อมูลไม่ถูกต้องจะแสดงข้อความแจ้งเตือนแทนการ crash */
    private void onDecrypt() {
        try {
            outputArea.setText(cipher.decrypt(inputArea.getText().strip()));
            setStatus("ถอดรหัสสำเร็จ");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void onCopy() {
        String text = outputArea.getText();
        if (text.isEmpty()) {
            setStatus("ยังไม่มีผลลัพธ์ให้คัดลอก");
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        setStatus("คัดลอกผลลัพธ์ไปยังคลิปบอร์ดแล้ว");
    }

    private void onClear() {
        inputArea.setText("");
        outputArea.setText("");
        currentQr = null;
        qrLabel.setIcon(null);
        qrLabel.setText("QR Code จะแสดงที่นี่หลังกดเข้ารหัส");
        saveQrBtn.setEnabled(false);
        setStatus("ล้างข้อมูลแล้ว");
    }

    // ---------------------------------------------------------------- QR Code

    /**
     * ดาวน์โหลดภาพ QR ด้วย SwingWorker (ทำงานเบื้องหลัง) เพื่อไม่ให้หน้าต่างค้างระหว่างรอเครือข่าย
     * doInBackground() รันนอก EDT ส่วน done() กลับมารันบน EDT จึงอัปเดต UI ได้อย่างปลอดภัย
     */
    private void generateQrAsync(String data) {
        encryptBtn.setEnabled(false);
        saveQrBtn.setEnabled(false);
        qrLabel.setIcon(null);
        qrLabel.setText("กำลังสร้าง QR Code...");

        new SwingWorker<BufferedImage, Void>() {
            @Override
            protected BufferedImage doInBackground() throws Exception {
                return qrService.generate(data, QR_SIZE);
            }

            @Override
            protected void done() {
                encryptBtn.setEnabled(true);
                try {
                    currentQr = get();
                    qrLabel.setText(null);
                    qrLabel.setIcon(new ImageIcon(currentQr));
                    saveQrBtn.setEnabled(true);
                    setStatus("สร้าง QR Code สำเร็จ");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    currentQr = null;
                    qrLabel.setText("สร้าง QR Code ไม่สำเร็จ");
                    Throwable cause = ex.getCause();
                    showError("สร้าง QR Code ไม่สำเร็จ: " + cause.getMessage()
                            + "\n(ผลการเข้ารหัสยังใช้งานได้ตามปกติ)");
                }
            }
        }.execute();
    }

    /** เปิด dialog เลือกที่เก็บไฟล์ แล้วบันทึกภาพ QR เป็น .png */
    private void onSaveQr() {
        if (currentQr == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("บันทึก QR Code");
        chooser.setSelectedFile(new File("qrcode.png"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }
        if (file.exists()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "มีไฟล์ " + file.getName() + " อยู่แล้ว ต้องการเขียนทับหรือไม่?",
                    "ยืนยันการเขียนทับ", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            ImageIO.write(currentQr, "png", file);
            setStatus("บันทึกไฟล์แล้ว: " + file.getAbsolutePath());
        } catch (IOException ex) {
            showError("บันทึกไฟล์ไม่สำเร็จ: " + ex.getMessage());
        }
    }

    // ---------------------------------------------------------------- ตัวช่วย

    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    private void showError(String message) {
        setStatus("เกิดข้อผิดพลาด");
        JOptionPane.showMessageDialog(this, message, "แจ้งเตือน", JOptionPane.WARNING_MESSAGE);
    }

    private static JTextArea createTextArea(boolean editable) {
        JTextArea area = new JTextArea(6, 36);
        area.setLineWrap(true);
        area.setWrapStyleWord(false);
        area.setEditable(editable);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        area.setMargin(new Insets(6, 6, 6, 6));
        return area;
    }

    private static TitledBorder titled(String title) {
        return BorderFactory.createTitledBorder(title);
    }
}
