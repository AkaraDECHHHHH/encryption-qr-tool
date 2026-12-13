import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Network layer: เรียก api.qrserver.com เพื่อสร้างภาพ QR Code
 * ไม่รู้จัก Swing เลย คืนค่าเป็น BufferedImage ให้ชั้น UI นำไปใช้ต่อ
 *
 * ข้อควรรู้: ข้อความที่ส่งไปสร้าง QR จะถูกส่งผ่านอินเทอร์เน็ตไปยังเซิร์ฟเวอร์ภายนอก (HTTPS)
 */
public class QrCodeService {

    private static final String ENDPOINT = "https://api.qrserver.com/v1/create-qr-code/";
    private static final int MAX_DATA_LENGTH = 900; // ขีดจำกัดโดยประมาณของ API

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /**
     * สร้าง QR Code จากข้อความ
     *
     * @param data ข้อความดิบ (เมธอดนี้จะทำ URL Encoding ให้เอง รองรับเว้นวรรค/ภาษาไทย/อักขระพิเศษ)
     * @param size ความกว้าง/สูงของภาพเป็นพิกเซล
     * @return ภาพ QR Code
     * @throws IOException ถ้าเครือข่ายขัดข้องหรือ API ตอบกลับผิดปกติ
     */
    public BufferedImage generate(String data, int size) throws IOException, InterruptedException {
        if (data == null || data.isEmpty()) {
            throw new IllegalArgumentException("ไม่มีข้อมูลสำหรับสร้าง QR Code");
        }
        if (data.length() > MAX_DATA_LENGTH) {
            throw new IllegalArgumentException(
                    "ข้อความยาวเกินไปสำหรับ QR Code (สูงสุด " + MAX_DATA_LENGTH + " ตัวอักษร)");
        }

        String encoded = URLEncoder.encode(data, StandardCharsets.UTF_8);
        URI uri = URI.create(ENDPOINT + "?size=" + size + "x" + size
                + "&format=png&data=" + encoded);

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();

        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            throw new IOException("QR API ตอบกลับด้วยสถานะ HTTP " + response.statusCode());
        }

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(response.body()));
        if (image == null) {
            throw new IOException("ข้อมูลที่ได้รับจาก API ไม่ใช่ไฟล์รูปภาพ");
        }
        return image;
    }
}
