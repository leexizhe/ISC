package sg.isc.registration.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import sg.isc.registration.testutil.TestImages;

class PassportPhotoTest {

    private static final String EXIF_MARKER = "GPS-SECRET-LOCATION";

    @ParameterizedTest
    @CsvSource({
        "413, 531, jpeg", // already passport size
        "1400, 1800, jpeg", // a large phone crop, scaled down
        "700, 900, png",
        "350, 450, jpeg", // the smallest accepted
        "350, 455, jpeg" // within the 2% ratio tolerance
    })
    void testNormalise_AcceptedPhoto(int width, int height, String format) {
        byte[] result = PassportPhoto.normalise(TestImages.image(width, height, format));

        BufferedImage decoded = TestImages.decode(result);
        assertThat(decoded.getWidth()).isEqualTo(PassportPhoto.WIDTH_PX);
        assertThat(decoded.getHeight()).isEqualTo(PassportPhoto.HEIGHT_PX);
        // JPEG start-of-image marker.
        assertThat(result[0]).isEqualTo((byte) 0xFF);
        assertThat(result[1]).isEqualTo((byte) 0xD8);
    }

    @ParameterizedTest
    @CsvSource({
        "600, 600", // square
        "900, 700", // landscape
        "350, 480" // too tall for 7:9
    })
    void testNormalise_WrongRatio(int width, int height) {
        assertThatThrownBy(() -> PassportPhoto.normalise(TestImages.image(width, height, "jpeg")))
                .isInstanceOf(PassportPhoto.InvalidPhotoException.class)
                .hasMessageContaining("7:9");
    }

    @Test
    void testNormalise_TooSmall() {
        assertThatThrownBy(() -> PassportPhoto.normalise(TestImages.image(210, 270, "jpeg")))
                .isInstanceOf(PassportPhoto.InvalidPhotoException.class)
                .hasMessageContaining("too small");
    }

    @Test
    void testNormalise_NotAnImage() {
        byte[] text = "this is not a photo".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> PassportPhoto.normalise(text))
                .isInstanceOf(PassportPhoto.InvalidPhotoException.class)
                .hasMessageContaining("not an image");
    }

    @Test
    void testNormalise_GifRejected() {
        assertThatThrownBy(() -> PassportPhoto.normalise(TestImages.image(413, 531, "gif")))
                .isInstanceOf(PassportPhoto.InvalidPhotoException.class)
                .hasMessageContaining("JPEG and PNG");
    }

    @Test
    void testNormalise_StripsMetadata() {
        byte[] withExif = TestImages.withExif(TestImages.passportJpeg(), EXIF_MARKER);
        assertThat(TestImages.contains(withExif, EXIF_MARKER)).isTrue();

        byte[] result = PassportPhoto.normalise(withExif);

        assertThat(TestImages.contains(result, EXIF_MARKER)).isFalse();
        assertThat(TestImages.contains(result, "Exif")).isFalse();
    }
}
