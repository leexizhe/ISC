package sg.isc.registration.testutil;

import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.http.HttpStatus;

public final class TestAssertions {

    private TestAssertions() {}

    public static TestResponse assertSuccess(TestResponse response) {
        assertThat(response.status().is2xxSuccessful())
                .as("expected 2xx but was %s: %s", response.status(), response.text())
                .isTrue();
        return response;
    }

    /** Asserts an RFC 9457 problem response with the given status and errorCode property. */
    public static TestResponse assertProblem(TestResponse response, HttpStatus status, String errorCode) {
        assertThat(response.status().value())
                .as("status of %s", response.text())
                .isEqualTo(status.value());
        assertThat(response.json().path("errorCode").asString()).isEqualTo(errorCode);
        return response;
    }
}
