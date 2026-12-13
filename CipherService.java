/**
 * Logic layer: ล้วนเป็นการประมวลผลข้อความ ไม่ยุ่งกับ UI หรือ Network
 *
 * อัลกอริทึม 2 ชั้น:
 *   Level 1 : ROT-13 (สลับตัวอักษร A-Z / a-z ไป 13 ตำแหน่ง)
 *   Level 2 : แปลงตัวเลข 0-9 แต่ละตัวเป็นเลขฐานสอง 4 บิต (เช่น 2 -> 0010)
 *
 * หมายเหตุ: เป็น classical cipher เพื่อการเรียนรู้ ไม่ปลอดภัยพอสำหรับข้อมูลจริง
 */
public final class CipherService {

    private static final int BITS_PER_DIGIT = 4;

    /** เข้ารหัส: ROT-13 ก่อน แล้วแปลงตัวเลขเป็นไบนารี 4 บิต */
    public String encrypt(String plainText) {
        requireText(plainText);
        return digitsToBinary(rot13(plainText));
    }

    /** ถอดรหัส: แปลงไบนารี 4 บิตกลับเป็นตัวเลข แล้ว ROT-13 อีกครั้ง (ROT-13 ย้อนกลับด้วยตัวเอง) */
    public String decrypt(String cipherText) {
        requireText(cipherText);
        return rot13(binaryToDigits(cipherText));
    }

    /** ROT-13: ตัวอักษรอังกฤษถูกสลับ ส่วนอักขระอื่น (ไทย, เว้นวรรค, สัญลักษณ์) คงเดิม */
    public String rot13(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            if (c >= 'a' && c <= 'z') {
                sb.append((char) ((c - 'a' + 13) % 26 + 'a'));
            } else if (c >= 'A' && c <= 'Z') {
                sb.append((char) ((c - 'A' + 13) % 26 + 'A'));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * แปลงเลข ASCII 0-9 เป็นไบนารี 4 บิต
     * ใช้การเช็ก '0'..'9' โดยตรง ไม่ใช้ Character.isDigit เพราะมันนับเลขไทย (๑๒๓) ด้วย
     * ซึ่งจะทำให้ข้อมูลเพี้ยนตอนถอดรหัส
     */
    private String digitsToBinary(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (isAsciiDigit(c)) {
                String bits = Integer.toBinaryString(c - '0');
                sb.append("0".repeat(BITS_PER_DIGIT - bits.length())).append(bits);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * แปลงไบนารี 4 บิตกลับเป็นตัวเลข พร้อมตรวจสอบความถูกต้อง
     * หลังเข้ารหัส เลขทุกตัวจะกลายเป็นกลุ่ม 0/1 ดังนั้นเมื่อเจอ '0' หรือ '1' ต้องเป็นต้นกลุ่ม 4 บิตเสมอ
     * (แก้บั๊กเดิมที่ substring(i, i+4) เกินความยาวแล้วเกิด StringIndexOutOfBoundsException)
     */
    private String binaryToDigits(String text) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '0' || c == '1') {
                if (i + BITS_PER_DIGIT > text.length()) {
                    throw new IllegalArgumentException(
                            "ข้อมูลไม่สมบูรณ์: กลุ่มเลขฐานสองที่ตำแหน่ง " + (i + 1) + " มีไม่ครบ 4 บิต");
                }
                String group = text.substring(i, i + BITS_PER_DIGIT);
                if (!group.matches("[01]{4}")) {
                    throw new IllegalArgumentException(
                            "ข้อมูลไม่ถูกต้อง: \"" + group + "\" ที่ตำแหน่ง " + (i + 1) + " ไม่ใช่เลขฐานสอง 4 บิต");
                }
                int value = Integer.parseInt(group, 2);
                if (value > 9) {
                    throw new IllegalArgumentException(
                            "ข้อมูลไม่ถูกต้อง: \"" + group + "\" มีค่า " + value + " (ต้องอยู่ในช่วง 0-9)");
                }
                sb.append(value);
                i += BITS_PER_DIGIT;
            } else if (isAsciiDigit(c)) {
                // เลข 2-9 โผล่ตรงๆ ไม่มีทางเกิดจากการเข้ารหัสของโปรแกรมนี้
                throw new IllegalArgumentException(
                        "ข้อมูลไม่ถูกต้อง: พบเลข '" + c + "' ที่ตำแหน่ง " + (i + 1)
                                + " (รหัสที่เข้ารหัสแล้วต้องมีเลขได้เฉพาะ 0 และ 1)");
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    private static boolean isAsciiDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static void requireText(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("กรุณากรอกข้อความก่อน");
        }
    }
}
