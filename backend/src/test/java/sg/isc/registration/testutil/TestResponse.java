package sg.isc.registration.testutil;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** A raw HTTP response; never thrown, so tests can assert on error statuses. */
public record TestResponse(HttpStatusCode status, HttpHeaders headers, byte[] body, JsonMapper jsonMapper) {

    public JsonNode json() {
        return jsonMapper.readTree(body);
    }

    public String text() {
        return new String(body, StandardCharsets.UTF_8);
    }

    public long id() {
        return json().path("id").asLong();
    }
}
