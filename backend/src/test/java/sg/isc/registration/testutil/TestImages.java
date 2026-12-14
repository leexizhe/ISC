package sg.isc.registration.testutil;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import sg.isc.registration.core.PassportPhoto;

/** Generated test images, so tests need no binary fixtures. */
public final class TestImages {

    private static final int JPEG_SOI_LENGTH = 2;

    private TestImages() {}

    public static byte[] passportJpeg() {
        return image(PassportPhoto.WIDTH_PX, PassportPhoto.HEIGHT_PX, "jpeg");
    }

    public static byte[] image(int width, int height, String format) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(0x2E, 0x6F, 0xB8));
        graphics.fillRect(0, 0, width, height);
        graphics.setColor(Color.WHITE);
        graphics.fillOval(width / 4, height / 6, width / 2, height / 2);
        graphics.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, format, out);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return out.toByteArray();
    }

    /** Inserts an EXIF (APP1) segment carrying {@code marker} right after the JPEG start-of-image marker. */
    public static byte[] withExif(byte[] jpeg, String marker) {
        byte[] payload = ("Exif\0\0" + marker).getBytes(StandardCharsets.ISO_8859_1);
        int segmentLength = payload.length + 2;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg, 0, JPEG_SOI_LENGTH);
        out.write(0xFF);
        out.write(0xE1);
        out.write(segmentLength >> 8);
        out.write(segmentLength & 0xFF);
        out.write(payload, 0, payload.length);
        out.write(jpeg, JPEG_SOI_LENGTH, jpeg.length - JPEG_SOI_LENGTH);
        return out.toByteArray();
    }

    public static BufferedImage decode(byte[] image) {
        try {
            return ImageIO.read(new ByteArrayInputStream(image));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public static boolean contains(byte[] haystack, String needle) {
        return new String(haystack, StandardCharsets.ISO_8859_1).contains(needle);
    }
}
