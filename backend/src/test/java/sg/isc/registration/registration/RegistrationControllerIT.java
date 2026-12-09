package sg.isc.registration.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static sg.isc.registration.testutil.TestAssertions.assertProblem;
import static sg.isc.registration.testutil.TestAssertions.assertSuccess;
import static sg.isc.registration.testutil.TestConstants.API;
import static sg.isc.registration.testutil.TestConstants.COURSE_CODE;
import static sg.isc.registration.testutil.TestConstants.OTHER_COURSE_CODE;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import sg.isc.registration.testutil.BaseControllerIT;
import sg.isc.registration.testutil.Concurrently;
import sg.isc.registration.testutil.TestIds;
import sg.isc.registration.testutil.TestResponse;
import tools.jackson.databind.JsonNode;

class RegistrationControllerIT extends BaseControllerIT {

    private static final int CONCURRENT_ATTEMPTS = 6;

    private long courseId;

    @BeforeEach
    void setUpCourse() {
        courseId = courseId(COURSE_CODE);
    }

    @Test
    void testRegister_LocalParticipant() {
        String nric = TestIds.randomNric();

        JsonNode registration = assertSuccess(register(courseId, nric)).json();

        assertThat(registration.path("status").asString()).isEqualTo("PENDING");
        assertThat(registration.path("attemptNo").asInt()).isEqualTo(1);
        assertThat(registration.path("courseCode").asString()).isEqualTo(COURSE_CODE);
        assertThat(registration.path("idNumber").asString()).isEqualTo(nric);
    }

    @Test
    void testRegister_ReturningParticipantIsLookedUp() {
        String nric = TestIds.randomNric();
        assertSuccess(register(courseId, nric));

        JsonNode participant = assertSuccess(api.get(API + "/participants/lookup?idNumber=" + nric))
                .json();

        assertThat(participant.path("nric").asString()).isEqualTo(nric);
    }

    @Test
    void testRegister_DuplicateOpenRegistration() {
        String nric = TestIds.randomNric();
        assertSuccess(register(courseId, nric));

        assertProblem(register(courseId, nric), HttpStatus.CONFLICT, "DUPLICATE_OPEN_REGISTRATION");
    }

    @Test
    void testRegister_ConcurrentDuplicatesOnlyOneWins() throws Exception {
        String nric = TestIds.randomNric();
        // The participant row exists first, so the racing requests only contend on the registration insert.
        assertSuccess(register(courseId(OTHER_COURSE_CODE), nric));

        List<TestResponse> responses = Concurrently.run(CONCURRENT_ATTEMPTS, index -> register(courseId, nric));

        Map<Integer, Long> byStatus = responses.stream()
                .collect(Collectors.groupingBy(response -> response.status().value(), Collectors.counting()));
        assertThat(byStatus).containsEntry(HttpStatus.CREATED.value(), 1L);
        assertThat(byStatus).containsEntry(HttpStatus.CONFLICT.value(), (long) CONCURRENT_ATTEMPTS - 1);
    }

    @Test
    void testRegister_InvalidNric() {
        TestResponse response = register(courseId, "S1234567A");

        assertProblem(response, HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
        assertThat(response.json().path("fieldErrors").has("participant.nricValid"))
                .isTrue();
    }

    @Test
    void testRegister_Unauthenticated() {
        TestResponse response = newClient().get(API + "/registrations");

        assertThat(response.status().value()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
    }

    @Test
    void testLogin_WrongPassword() {
        assertProblem(login(newClient(), "it-counter", "wrong"), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
    }

    @Test
    void testCancel_Pending() {
        long registrationId = registerPending(courseId);

        JsonNode registration = assertSuccess(cancel(registrationId)).json();

        assertThat(registration.path("status").asString()).isEqualTo("CANCELLED");
    }

    @Test
    void testCancel_AlreadyCancelled() {
        long registrationId = registerPending(courseId);
        assertSuccess(cancel(registrationId));

        assertProblem(cancel(registrationId), HttpStatus.UNPROCESSABLE_CONTENT, "REGISTRATION_NOT_CANCELLABLE");
    }

    @Test
    void testCancel_Unknown() {
        assertProblem(cancel(Long.MAX_VALUE), HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND");
    }

    @Test
    void testLookup_Unknown() {
        assertProblem(
                api.get(API + "/participants/lookup?idNumber=" + TestIds.randomNric()),
                HttpStatus.NOT_FOUND,
                "PARTICIPANT_NOT_FOUND");
    }

    @Test
    void testList_FilterByStatusAndCourse() {
        long registrationId = registerPending(courseId);

        JsonNode registrations = assertSuccess(api.get(API + "/registrations?status=PENDING&courseId=" + courseId))
                .json();

        Map<Long, JsonNode> byId = registrations
                .valueStream()
                .collect(Collectors.toMap(node -> node.path("id").asLong(), Function.identity()));
        assertThat(byId).containsKey(registrationId);
        assertThat(byId.values())
                .allSatisfy(node -> assertThat(node.path("status").asString()).isEqualTo("PENDING"));
    }
}
