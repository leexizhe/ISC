package sg.isc.registration.core;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

/**
 * Turns an uploaded photo into a standard passport photo: 35 x 45 mm at 300 dpi (413 x 531 px), JPEG. The crop itself
 * happens in the browser; this checks the 7:9 ratio and re-encodes, which also drops all metadata (EXIF, GPS).
 */
public final class PassportPhoto {

    public static final int WIDTH_PX = 413;
    public static final int HEIGHT_PX = 531;
    public static final String CONTENT_TYPE = "image/jpeg";

    private static final double ASPECT_RATIO = 35.0 / 45.0;
    private static final double ASPECT_TOLERANCE = 0.02;
    private static final int MIN_WIDTH_PX = 350;
    private static final int MIN_HEIGHT_PX = 450;
    // Checked from the header before decoding, so a huge image cannot exhaust memory.
    private static final int MAX_SIDE_PX = 8000;
    private static final Set<String> ACCEPTED_FORMATS = Set.of("jpeg", "png");
    private static final float JPEG_QUALITY = 0.9f;

    private PassportPhoto() {}

    /** Thrown with a message that can be shown to the counter officer as is. */
    public static class InvalidPhotoException extends RuntimeException {
        public InvalidPhotoException(String message) {
            super(message);
        }
    }

    public static byte[] normalise(byte[] input) {
        return writeJpeg(scale(read(input)));
    }

    private static BufferedImage read(byte[] input) {
        try (ImageInputStream stream = ImageIO.createImageInputStream(new ByteArrayInputStream(input))) {
            Iterator<ImageReader> readers = stream == null ? null : ImageIO.getImageReaders(stream);
            if (readers == null || !readers.hasNext()) {
                throw new InvalidPhotoException("The file is not an image. Upload a JPEG or PNG photo.");
            }
            ImageReader reader = readers.next();
            try {
                if (!ACCEPTED_FORMATS.contains(reader.getFormatName().toLowerCase(Locale.ROOT))) {
                    throw new InvalidPhotoException("Only JPEG and PNG photos are accepted.");
                }
                reader.setInput(stream, true, true);
                if (reader.getWidth(0) > MAX_SIDE_PX || reader.getHeight(0) > MAX_SIDE_PX) {
                    throw new InvalidPhotoException("The photo is larger than " + MAX_SIDE_PX + " pixels per side.");
                }
                // Also from the header: a wrong crop is rejected without decoding the pixels.
                validateDimensions(reader.getWidth(0), reader.getHeight(0));
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new InvalidPhotoException("The photo could not be read. Upload a JPEG or PNG photo.");
        }
    }

    private static void validateDimensions(int width, int height) {
        double ratio = (double) width / height;
        if (Math.abs(ratio - ASPECT_RATIO) > ASPECT_RATIO * ASPECT_TOLERANCE) {
            throw new InvalidPhotoException("Crop the photo to passport size (35 x 45 mm, width:height 7:9).");
        }
        if (width < MIN_WIDTH_PX || height < MIN_HEIGHT_PX) {
            throw new InvalidPhotoException(
                    "The photo is too small. Use at least " + MIN_WIDTH_PX + " x " + MIN_HEIGHT_PX + " pixels.");
        }
    }

    /** Halves the image until it is close to the target, then draws it at the target size, to avoid aliasing. */
    private static BufferedImage scale(BufferedImage source) {
        BufferedImage current = source;
        while (current.getWidth() / 2 >= WIDTH_PX && current.getHeight() / 2 >= HEIGHT_PX) {
            current = draw(current, current.getWidth() / 2, current.getHeight() / 2);
        }
        return draw(current, WIDTH_PX, HEIGHT_PX);
    }

    // Drawn onto an opaque RGB canvas with a white background, so transparent PNG areas become white, not black.
    private static BufferedImage draw(BufferedImage image, int width, int height) {
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(image, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private static byte[] writeJpeg(BufferedImage image) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(out)) {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(JPEG_QUALITY);
            writer.setOutput(stream);
            // No metadata is passed on, so nothing from the original file survives.
            writer.write(null, new IIOImage(image, null, null), param);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot encode passport photo", ex);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }
}
