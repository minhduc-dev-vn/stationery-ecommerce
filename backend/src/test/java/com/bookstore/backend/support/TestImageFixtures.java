package com.bookstore.backend.support;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Base64;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;

/**
 * Bộ fixture hình ảnh thật nhỏ (4x4 pixel, giải mã được bằng ImageIO) và các mẫu lỗi (chỉ có magic
 * bytes, cắt cụt, vượt kích thước pixel) dùng chung cho unit test và integration test.
 */
public final class TestImageFixtures {

  // Hai mẫu 16 byte cũ trước T06.2-FIX: giữ lại làm negative test để chứng minh backend từ chối
  public static final byte[] HEADER_ONLY_WEBP_16_BYTES =
      new byte[] {
        'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '
      };

  public static final byte[] HEADER_ONLY_PNG_16_BYTES =
      new byte[] {
        (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 'I', 'H', 'D', 'R'
      };

  public static final byte[] HEADER_ONLY_JPEG_BYTES =
      new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F'};

  // Ảnh WebP 4x4 thật (VP8 lossy & VP8L lossless), giải mã được hoàn chỉnh
  private static final byte[] VALID_WEBP_BYTES =
      Base64.getDecoder()
          .decode(
              "UklGRjoAAABXRUJQVlA4IC4AAAAQAgCdASoEAAQAAUAmJaACdLoB+AH4AAPIAP7tTd/9QWCsy/ew/+jBcBwPeEAA");

  private static final byte[] VALID_WEBP_BYTES_ALT =
      Base64.getDecoder()
          .decode(
              "UklGRjoAAABXRUJQVlA4IC4AAADQAQCdASoEAAQAAUAmJaACdLoB+AADsAD+694v/KVeCxujz/7sn+2T/bJ/8YAA");

  private static final byte[] VALID_LOSSLESS_WEBP_BYTES =
      Base64.getDecoder().decode("UklGRh4AAABXRUJQVlA4TBEAAAAvA8AAAAdQvHoUuf+BiOh/AAA=");

  private static final byte[] VALID_PNG_BYTES = renderImage("png", new Color(30, 120, 200));
  private static final byte[] VALID_PNG_BYTES_ALT = renderImage("png", new Color(210, 80, 40));
  private static final byte[] VALID_JPEG_BYTES = renderImage("jpg", new Color(40, 160, 90));

  private TestImageFixtures() {}

  private static byte[] renderImage(String format, Color color) {
    BufferedImage img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = img.createGraphics();
    try {
      g.setColor(color);
      g.fillRect(0, 0, 4, 4);
    } finally {
      g.dispose();
    }
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try {
      if (!ImageIO.write(img, format, out)) {
        throw new IllegalStateException("Không thể tạo fixture ảnh " + format);
      }
      return out.toByteArray();
    } catch (IOException e) {
      throw new IllegalStateException("Lỗi tạo fixture ảnh " + format, e);
    }
  }

  public static byte[] validPngBytes() {
    return VALID_PNG_BYTES.clone();
  }

  public static byte[] validPngBytesAlt() {
    return VALID_PNG_BYTES_ALT.clone();
  }

  public static byte[] validJpegBytes() {
    return VALID_JPEG_BYTES.clone();
  }

  public static byte[] validWebpBytes() {
    return VALID_WEBP_BYTES.clone();
  }

  public static byte[] validWebpBytesAlt() {
    return VALID_WEBP_BYTES_ALT.clone();
  }

  public static byte[] validLosslessWebpBytes() {
    return VALID_LOSSLESS_WEBP_BYTES.clone();
  }

  public static byte[] truncatedPngBytes() {
    return Arrays.copyOf(VALID_PNG_BYTES, Math.max(20, VALID_PNG_BYTES.length / 2));
  }

  public static byte[] truncatedJpegBytes() {
    return Arrays.copyOf(VALID_JPEG_BYTES, Math.max(20, VALID_JPEG_BYTES.length / 2));
  }

  public static byte[] truncatedWebpBytes() {
    return Arrays.copyOf(VALID_WEBP_BYTES, 28);
  }

  /**
   * Tạo file PNG nhỏ (~57 byte) có header IHDR hợp lệ nhưng khai báo kích thước pixel lớn (ví dụ
   * 5000x5000) để kiểm thử cơ chế chặn kích thước ảnh trước khi giải mã toàn bộ pixel.
   */
  public static byte[] oversizedDimensionPngBytes(int width, int height) {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      DataOutputStream dos = new DataOutputStream(out);
      // PNG signature
      dos.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});

      // IHDR chunk (13 bytes data)
      ByteArrayOutputStream ihdrData = new ByteArrayOutputStream();
      DataOutputStream ihdrDos = new DataOutputStream(ihdrData);
      ihdrDos.writeInt(width);
      ihdrDos.writeInt(height);
      ihdrDos.writeByte(8); // bit depth
      ihdrDos.writeByte(2); // RGB color type
      ihdrDos.writeByte(0); // compression
      ihdrDos.writeByte(0); // filter
      ihdrDos.writeByte(0); // interlace
      writePngChunk(dos, "IHDR", ihdrData.toByteArray());

      // IEND chunk (0 bytes data)
      writePngChunk(dos, "IEND", new byte[0]);
      dos.flush();
      return out.toByteArray();
    } catch (IOException e) {
      throw new IllegalStateException("Không thể tạo PNG header vượt kích thước", e);
    }
  }

  private static void writePngChunk(DataOutputStream dos, String type, byte[] data)
      throws IOException {
    byte[] typeBytes = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    dos.writeInt(data.length);
    dos.write(typeBytes);
    dos.write(data);
    CRC32 crc = new CRC32();
    crc.update(typeBytes);
    crc.update(data);
    dos.writeInt((int) crc.getValue());
  }
}
