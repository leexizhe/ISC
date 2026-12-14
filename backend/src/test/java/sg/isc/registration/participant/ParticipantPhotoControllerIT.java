package sg.isc.registration.participant;

import static org.assertj.core.api.Assertions.assertThat;
import static sg.isc.registration.testutil.TestAssertions.assertProblem;
import static sg.isc.registration.testutil.TestAssertions.assertSuccess;
import static sg.isc.registration.testutil.TestConstants.API;
import static sg.isc.registration.testutil.TestConstants.COURSE_CODE;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import sg.isc.registration.core.PassportPhoto;
import sg.isc.registration.testutil.BaseControllerIT;
import sg.isc.registration.testutil.Concurrently;
import sg.isc.registration.testutil.TestIds;
import sg.isc.registration.testutil.TestImages;
import sg.isc.registration.testutil.TestResponse;
import tools.jackson.databind.JsonNode;

class ParticipantPhotoControllerIT extends BaseControllerIT {

    private static final int CAPACITY = 2;
    private static final int CONCURRENT_UPLOADS = 4;
    // Just over spring.servlet.multipart.max-file-size (5 MB).
    private static final int OVERSIZED_UPLOAD_BYTES = 5 * 1024 * 1024 + 100 * 1024;
    private static final Pattern PDF_IMAGE = Pattern.compile("/Subtype\\s*/Image");

    private long courseId;

    @BeforeEach
    void setUpCourse() {
        courseId = courseId(COURSE_CODE);
    }

    @Test
    void testSavePhoto_Valid() {
        long participantId = registerParticipant();

        JsonNode participant = assertSuccess(uploadPhoto(participantId, TestImages.passportJpeg()))
                .json();

        String photoUrl = participant.path("photoUrl").asString();
        assertThat(photoUrl).matches(API + "/participants/" + participantId + "/photo\\?v=\\d+");
        assertThat(participantDetail(participantId).path("photoUrl").asString()).isEqualTo(photoUrl);
        TestResponse photo = assertSuccess(getPhoto(participantId));
        assertThat(photo.headers().getContentType()).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(photo.headers().getFirst(HttpHeaders.CACHE_CONTROL)).contains("private", "max-age");
        assertPassportSize(photo.body());
    }

    @Test
    void testSavePhoto_LargePngScaledDown() {
        long participantId = registerParticipant();

        assertSuccess(uploadPhoto(participantId, TestImages.image(1400, 1800, "png")));

        assertPassportSize(assertSuccess(getPhoto(participantId)).body());
    }

    @Test
    void testSavePhoto_WrongRatio() {
        long participantId = registerParticipant();

        assertProblem(
                uploadPhoto(participantId, TestImages.image(800, 600, "jpeg")),
                HttpStatus.UNPROCESSABLE_CONTENT,
                "PHOTO_INVALID");
        assertThat(participantDetail(participantId).path("photoUrl").isNull()).isTrue();
    }

    @Test
    void testSavePhoto_NotAnImage() {
        long participantId = registerParticipant();

        assertProblem(
                uploadPhoto(participantId, "not an image".getBytes()),
                HttpStatus.UNPROCESSABLE_CONTENT,
                "PHOTO_INVALID");
    }

    @Test
    void testSavePhoto_TooLarge() {
        long participantId = registerParticipant();
        byte[] oversized = new byte[OVERSIZED_UPLOAD_BYTES];
        new Random(1).nextBytes(oversized);

        assertProblem(uploadPhoto(participantId, oversized), HttpStatus.CONTENT_TOO_LARGE, "UPLOAD_TOO_LARGE");
    }

    @Test
    void testSavePhoto_UnknownParticipant() {
        assertProblem(
                uploadPhoto(Long.MAX_VALUE, TestImages.passportJpeg()), HttpStatus.NOT_FOUND, "PARTICIPANT_NOT_FOUND");
    }

    @Test
    void testSavePhoto_ReplaceServesNewPhoto() {
        long participantId = registerParticipant();
        String firstUrl = assertSuccess(uploadPhoto(participantId, TestImages.passportJpeg()))
                .json()
                .path("photoUrl")
                .asString();
        byte[] firstPhoto = assertSuccess(getPhoto(participantId)).body();

        String secondUrl = assertSuccess(uploadPhoto(participantId, TestImages.image(700, 900, "png")))
                .json()
                .path("photoUrl")
                .asString();

        assertThat(secondUrl).isNotEqualTo(firstUrl);
        assertThat(assertSuccess(getPhoto(participantId)).body()).isNotEqualTo(firstPhoto);
    }

    @Test
    void testSavePhoto_ConcurrentUploads() throws Exception {
        long participantId = registerParticipant();

        List<TestResponse> responses = Concurrently.run(
                CONCURRENT_UPLOADS, index -> uploadPhoto(participantId, TestImages.image(700, 900, "jpeg")));

        // One atomic upsert per upload: every request succeeds and exactly one photo remains, last write wins.
        responses.forEach(response -> assertThat(response.status().value()).isEqualTo(HttpStatus.OK.value()));
        assertPassportSize(assertSuccess(getPhoto(participantId)).body());
        assertThat(participantDetail(participantId).path("photoUrl").isNull()).isFalse();
    }

    @Test
    void testDeletePhoto() {
        long participantId = registerParticipant();
        assertSuccess(uploadPhoto(participantId, TestImages.passportJpeg()));

        assertThat(deletePhoto(participantId).status().value()).isEqualTo(HttpStatus.NO_CONTENT.value());

        assertProblem(getPhoto(participantId), HttpStatus.NOT_FOUND, "PHOTO_NOT_FOUND");
        assertThat(participantDetail(participantId).path("photoUrl").isNull()).isTrue();
        assertProblem(deletePhoto(participantId), HttpStatus.NOT_FOUND, "PHOTO_NOT_FOUND");
    }

    @Test
    void testCertificatePdf_IncludesPhoto() {
        JsonNode registered =
                assertSuccess(register(courseId, TestIds.randomNric())).json();
        long withPhoto = registered.path("id").asLong();
        long withoutPhoto = registerPending(courseId);
        assertSuccess(uploadPhoto(registered.path("participantId").asLong(), TestImages.passportJpeg()));
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, List.of(withPhoto, withoutPhoto)));
        assertSuccess(recordResult(examSessionId, withPhoto, "PASS"));
        assertSuccess(recordResult(examSessionId, withoutPhoto, "PASS"));

        JsonNode detail = assertSuccess(release(examSessionId)).json();

        assertThat(PDF_IMAGE.matcher(certificatePdfText(detail, withPhoto)).find())
                .isTrue();
        assertThat(PDF_IMAGE.matcher(certificatePdfText(detail, withoutPhoto)).find())
                .isFalse();
        verifyMailsSent(2);
    }

    private long registerParticipant() {
        return assertSuccess(register(courseId, TestIds.randomNric()))
                .json()
                .path("participantId")
                .asLong();
    }

    private JsonNode participantDetail(long participantId) {
        return assertSuccess(getParticipant(participantId)).json().path("participant");
    }

    private String certificatePdfText(JsonNode sessionDetail, long registrationId) {
        long certificateId = findRegistration(sessionDetail, registrationId)
                .path("certificateId")
                .asLong();
        return assertSuccess(certificatePdf(certificateId)).text();
    }

    private static void assertPassportSize(byte[] jpeg) {
        BufferedImage image = TestImages.decode(jpeg);
        assertThat(image.getWidth()).isEqualTo(PassportPhoto.WIDTH_PX);
        assertThat(image.getHeight()).isEqualTo(PassportPhoto.HEIGHT_PX);
    }
}
