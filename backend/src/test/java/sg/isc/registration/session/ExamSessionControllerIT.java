package sg.isc.registration.session;

import static org.assertj.core.api.Assertions.assertThat;
import static sg.isc.registration.testutil.TestAssertions.assertProblem;
import static sg.isc.registration.testutil.TestAssertions.assertSuccess;
import static sg.isc.registration.testutil.TestConstants.API;
import static sg.isc.registration.testutil.TestConstants.COURSE_CODE;
import static sg.isc.registration.testutil.TestConstants.OTHER_COURSE_CODE;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import sg.isc.registration.testutil.BaseControllerIT;
import sg.isc.registration.testutil.Concurrently;
import sg.isc.registration.testutil.TestResponse;
import tools.jackson.databind.JsonNode;

class ExamSessionControllerIT extends BaseControllerIT {

    private static final int CAPACITY = 3;

    private long courseId;

    @BeforeEach
    void setUpCourse() {
        courseId = courseId(COURSE_CODE);
    }

    @Test
    void testCreate_SchedulesRegistrations() {
        List<Long> registrationIds = registerPending(courseId, 2);

        JsonNode detail = assertSuccess(createSession(courseId, today(), CAPACITY, registrationIds))
                .json();

        assertThat(detail.path("session").path("status").asString()).isEqualTo("PLANNED");
        assertThat(detail.path("session").path("participantCount").asLong()).isEqualTo(2);
        assertThat(detail.path("registrations"))
                .allSatisfy(registration ->
                        assertThat(registration.path("status").asString()).isEqualTo("SCHEDULED"));
    }

    @Test
    void testCreate_ExamDateInPast() {
        List<Long> registrationIds = registerPending(courseId, 1);

        assertProblem(
                createSession(courseId, today().minusDays(1), CAPACITY, registrationIds),
                HttpStatus.UNPROCESSABLE_CONTENT,
                "EXAM_DATE_IN_PAST");
    }

    @Test
    void testCreate_MoreRegistrationsThanCapacity() {
        List<Long> registrationIds = registerPending(courseId, 2);

        TestResponse response = createSession(courseId, today(), 1, registrationIds);

        assertProblem(response, HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertThat(response.json().path("fieldErrors").has("capacitySufficient"))
                .isTrue();
    }

    @Test
    void testCreate_CourseMismatch() {
        List<Long> registrationIds = List.of(registerPending(courseId(OTHER_COURSE_CODE)));

        assertProblem(
                createSession(courseId, today(), CAPACITY, registrationIds),
                HttpStatus.UNPROCESSABLE_CONTENT,
                "COURSE_MISMATCH");
    }

    @Test
    void testCreate_RegistrationAlreadyScheduled() {
        List<Long> registrationIds = registerPending(courseId, 1);
        assertSuccess(createSession(courseId, today(), CAPACITY, registrationIds));

        assertProblem(
                createSession(courseId, today(), CAPACITY, registrationIds),
                HttpStatus.CONFLICT,
                "REGISTRATION_STATE_CHANGED");
    }

    @Test
    void testAddRegistrations_ConcurrentAddsRespectCapacity() throws Exception {
        long examSessionId = assertSuccess(createSession(courseId, today(), 2, registerPending(courseId, 1)))
                .json()
                .path("session")
                .path("id")
                .asLong();
        List<Long> candidates = registerPending(courseId, 2);

        List<TestResponse> responses = Concurrently.run(
                candidates.size(), index -> addToSession(examSessionId, List.of(candidates.get(index))));

        assertThat(responses)
                .filteredOn(response -> response.status().is2xxSuccessful())
                .hasSize(1);
        assertThat(responses)
                .filteredOn(response -> !response.status().is2xxSuccessful())
                .singleElement()
                .satisfies(response ->
                        assertProblem(response, HttpStatus.UNPROCESSABLE_CONTENT, "SESSION_CAPACITY_EXCEEDED"));
        JsonNode detail =
                assertSuccess(api.get(API + "/sessions/" + examSessionId)).json();
        assertThat(detail.path("session").path("participantCount").asLong()).isEqualTo(2);
    }

    @Test
    void testAddRegistrations_NotifiedSessionEmailsOnlyNewcomersAndCoordinator() {
        List<Long> notifiedIds = registerPending(courseId, 2);
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, notifiedIds));
        assertSuccess(notifySession(examSessionId));
        verifyMailsSent(notifiedIds.size() + 1);
        long newcomerId = registerPending(courseId);

        assertSuccess(addToSession(examSessionId, List.of(newcomerId)));

        // One more participant notice and one more roster; the two already notified get nothing new.
        verifyMailsSent(notifiedIds.size() + 1 + 2);
        JsonNode emails = assertSuccess(api.get(API + "/emails?size=50&examSessionId=" + examSessionId))
                .json()
                .path("content");
        assertThat(emails.valueStream()
                        .map(email -> email.path("registrationId").asLong(0)))
                .containsExactlyInAnyOrder(notifiedIds.get(0), notifiedIds.get(1), newcomerId, 0L, 0L);
    }

    @Test
    void testRemoveRegistration_ReturnsToPending() {
        List<Long> registrationIds = registerPending(courseId, 2);
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, registrationIds));

        JsonNode detail = assertSuccess(removeFromSession(examSessionId, registrationIds.getFirst()))
                .json();

        assertThat(detail.path("session").path("participantCount").asLong()).isEqualTo(1);
        JsonNode registrations = assertSuccess(api.get(API + "/registrations?status=PENDING&courseId=" + courseId))
                .json();
        assertThat(registrations.findValues("id"))
                .anySatisfy(id -> assertThat(id.asLong()).isEqualTo(registrationIds.getFirst()));
    }

    @Test
    void testRemoveRegistration_NotInSession() {
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, registerPending(courseId, 1)));

        assertProblem(
                removeFromSession(examSessionId, registerPending(courseId)),
                HttpStatus.NOT_FOUND,
                "REGISTRATION_NOT_IN_SESSION");
    }

    @Test
    void testNotify_EmailsParticipantsAndCoordinator() {
        List<Long> registrationIds = registerPending(courseId, 2);
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, registrationIds));

        JsonNode detail = assertSuccess(notifySession(examSessionId)).json();

        assertThat(detail.path("session").path("status").asString()).isEqualTo("NOTIFIED");
        verifyMailsSent(registrationIds.size() + 1);
    }

    @Test
    void testRelease_PassIssuesCertificateAndFailInvitesReregistration() {
        List<Long> registrationIds = registerPending(courseId, 2);
        long passedId = registrationIds.get(0);
        long failedId = registrationIds.get(1);
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, registrationIds));
        assertSuccess(recordResult(examSessionId, passedId, "PASS"));
        assertSuccess(recordResult(examSessionId, failedId, "FAIL"));

        JsonNode detail = assertSuccess(release(examSessionId)).json();

        assertThat(detail.path("session").path("status").asString()).isEqualTo("RESULTS_RELEASED");
        JsonNode passed = findRegistration(detail, passedId);
        assertThat(passed.path("status").asString()).isEqualTo("PASSED");
        assertThat(passed.path("certNo").asString()).startsWith("ISC-" + COURSE_CODE + "-");
        assertThat(findRegistration(detail, failedId).path("status").asString()).isEqualTo("FAILED");
        assertThat(findRegistration(detail, failedId).path("certificateId").isNull())
                .isTrue();
        verifyMailsSent(2);

        TestResponse pdf = certificatePdf(passed.path("certificateId").asLong());
        assertSuccess(pdf);
        assertThat(pdf.headers().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(pdf.text()).startsWith("%PDF");
    }

    @Test
    void testRelease_ResultsIncomplete() {
        List<Long> registrationIds = registerPending(courseId, 2);
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, registrationIds));
        assertSuccess(recordResult(examSessionId, registrationIds.getFirst(), "PASS"));

        assertProblem(release(examSessionId), HttpStatus.UNPROCESSABLE_CONTENT, "RESULTS_INCOMPLETE");
    }

    @Test
    void testRelease_Twice() {
        long registrationId = registerPending(courseId);
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, List.of(registrationId)));
        assertSuccess(recordResult(examSessionId, registrationId, "ABSENT"));
        assertSuccess(release(examSessionId));

        assertProblem(release(examSessionId), HttpStatus.UNPROCESSABLE_CONTENT, "SESSION_ALREADY_RELEASED");
    }

    @Test
    void testDetail_CanReregisterOnlyUntilReregistered() {
        List<Long> registrationIds = registerPending(courseId, 2);
        long passedId = registrationIds.get(0);
        long failedId = registrationIds.get(1);
        long examSessionId = sessionId(createSession(courseId, today(), CAPACITY, registrationIds));
        assertSuccess(recordResult(examSessionId, passedId, "PASS"));
        assertSuccess(recordResult(examSessionId, failedId, "FAIL"));
        JsonNode released = assertSuccess(release(examSessionId)).json();
        assertThat(findRegistration(released, passedId).path("canReregister").asBoolean())
                .isFalse();
        assertThat(findRegistration(released, failedId).path("canReregister").asBoolean())
                .isTrue();

        JsonNode next = assertSuccess(reregister(failedId)).json();

        assertThat(next.path("status").asString()).isEqualTo("PENDING");
        assertThat(next.path("attemptNo").asInt()).isEqualTo(2);
        JsonNode detail =
                assertSuccess(api.get(API + "/sessions/" + examSessionId)).json();
        assertThat(findRegistration(detail, failedId).path("canReregister").asBoolean())
                .isFalse();
        assertProblem(reregister(failedId), HttpStatus.CONFLICT, "DUPLICATE_OPEN_REGISTRATION");
    }

    @Test
    void testDetail_Unknown() {
        assertProblem(api.get(API + "/sessions/" + Long.MAX_VALUE), HttpStatus.NOT_FOUND, "EXAM_SESSION_NOT_FOUND");
    }
}
