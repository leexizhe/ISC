package sg.isc.registration.testutil;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static sg.isc.registration.testutil.TestAssertions.assertSuccess;
import static sg.isc.registration.testutil.TestConstants.API;
import static sg.isc.registration.testutil.TestConstants.COORDINATOR_EMAIL;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import sg.isc.registration.common.IscProperties;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Full-stack IT base: real MySQL (Testcontainers), real HTTP with session cookie and CSRF, logged in as the counter.
 * Only the SMTP boundary is mocked.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestContainerConfig.class)
public abstract class BaseControllerIT {

    protected static final long MAIL_TIMEOUT_MS = 10_000;

    @LocalServerPort
    private int port;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private IscProperties iscProperties;

    @Value("${isc.admin.username}")
    private String username;

    @Value("${isc.admin.password}")
    private String password;

    @MockitoBean
    protected JavaMailSender mailSender;

    protected ApiClient api;

    @BeforeEach
    void setUpLoggedInClient() {
        stubMailSender();
        api = newClient();
        assertSuccess(login(api, username, password));
    }

    protected ApiClient newClient() {
        ApiClient client = new ApiClient(port, jsonMapper);
        // The first response sets the XSRF-TOKEN cookie that every later write must echo back.
        client.get(API + "/auth/me");
        return client;
    }

    protected LocalDate today() {
        return LocalDate.now(iscProperties.zone());
    }

    // ---- Mail boundary ----

    protected void stubMailSender() {
        when(mailSender.createMimeMessage()).thenAnswer(invocation -> new MimeMessage((Session) null));
    }

    protected void verifyMailsSent(int count) {
        verify(mailSender, timeout(MAIL_TIMEOUT_MS).times(count)).send(any(MimeMessage.class));
    }

    // ---- Auth ----

    protected TestResponse login(ApiClient client, String loginUsername, String loginPassword) {
        return client.post(API + "/auth/login", """
                {"username": "%s", "password": "%s"}
                """.formatted(loginUsername, loginPassword));
    }

    // ---- Courses ----

    protected long courseId(String code) {
        JsonNode courses = assertSuccess(api.get(API + "/courses")).json();
        for (JsonNode course : courses) {
            if (course.path("code").asString().equals(code)) {
                return course.path("id").asLong();
            }
        }
        throw new IllegalArgumentException("No course " + code);
    }

    // ---- Registrations ----

    protected TestResponse register(long courseId, String nric) {
        return api.post(API + "/registrations", """
                {
                  "courseId": %d,
                  "participant": {
                    "residency": "LOCAL",
                    "fullName": "Test Candidate %s",
                    "dateOfBirth": "1990-05-17",
                    "email": "%s@candidate.test",
                    "mobile": "+65 9123 4567",
                    "nric": "%s",
                    "citizenship": "SINGAPORE_CITIZEN"
                  }
                }
                """.formatted(courseId, nric, nric.toLowerCase(), nric));
    }

    protected long registerPending(long courseId) {
        return assertSuccess(register(courseId, TestIds.randomNric())).id();
    }

    protected List<Long> registerPending(long courseId, int count) {
        return IntStream.range(0, count)
                .mapToObj(index -> registerPending(courseId))
                .toList();
    }

    protected TestResponse cancel(long registrationId) {
        return api.patch(API + "/registrations/" + registrationId + "/cancel");
    }

    // ---- Exam sessions ----

    protected TestResponse createSession(long courseId, LocalDate examDate, int capacity, List<Long> registrationIds) {
        return api.post(API + "/sessions", """
                {
                  "courseId": %d,
                  "session": {
                    "examDate": "%s",
                    "startTime": "09:00",
                    "venue": "ISC Simulator Room 1",
                    "coordinatorName": "Test Coordinator",
                    "coordinatorEmail": "%s",
                    "capacity": %d
                  },
                  "registrationIds": [%s]
                }
                """.formatted(
                        courseId, examDate, COORDINATOR_EMAIL, capacity, joinIds(registrationIds)));
    }

    protected TestResponse addToSession(long examSessionId, List<Long> registrationIds) {
        return api.post(API + "/sessions/" + examSessionId + "/registrations", """
                {"registrationIds": [%s]}
                """.formatted(joinIds(registrationIds)));
    }

    protected TestResponse removeFromSession(long examSessionId, long registrationId) {
        return api.delete(API + "/sessions/" + examSessionId + "/registrations/" + registrationId);
    }

    protected TestResponse notifySession(long examSessionId) {
        return api.post(API + "/sessions/" + examSessionId + "/notify", "{}");
    }

    protected TestResponse recordResult(long examSessionId, long registrationId, String result) {
        return api.put(API + "/sessions/" + examSessionId + "/results", """
                {"results": [{"registrationId": %d, "result": "%s", "remarks": null}]}
                """.formatted(registrationId, result));
    }

    protected TestResponse release(long examSessionId) {
        return api.post(API + "/sessions/" + examSessionId + "/release", "{}");
    }

    protected TestResponse reregister(long registrationId) {
        return api.post(API + "/registrations/" + registrationId + "/reregister", "{}");
    }

    protected TestResponse certificatePdf(long certificateId) {
        return api.get(API + "/certificates/" + certificateId + "/pdf");
    }

    /** The new session's id from a successful {@link #createSession} response. */
    protected static long sessionId(TestResponse createResponse) {
        return assertSuccess(createResponse).json().path("session").path("id").asLong();
    }

    // ---- Participant photos ----

    protected TestResponse uploadPhoto(long participantId, byte[] image) {
        return api.postFile(API + "/participants/" + participantId + "/photo", "file", "photo.jpg", image);
    }

    protected TestResponse getPhoto(long participantId) {
        return api.get(API + "/participants/" + participantId + "/photo");
    }

    protected TestResponse deletePhoto(long participantId) {
        return api.delete(API + "/participants/" + participantId + "/photo");
    }

    protected TestResponse getParticipant(long participantId) {
        return api.get(API + "/participants/" + participantId);
    }

    protected static JsonNode findRegistration(JsonNode sessionDetail, long registrationId) {
        for (JsonNode registration : sessionDetail.path("registrations")) {
            if (registration.path("id").asLong() == registrationId) {
                return registration;
            }
        }
        throw new IllegalArgumentException("Registration " + registrationId + " not in session");
    }

    private static String joinIds(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }
}
