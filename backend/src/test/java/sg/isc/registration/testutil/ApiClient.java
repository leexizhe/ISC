package sg.isc.registration.testutil;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.http.HttpClient;
import java.util.Optional;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/** A browser-like client: keeps the session cookie and echoes the XSRF-TOKEN cookie back as the X-XSRF-TOKEN header. */
public class ApiClient {

    private static final String XSRF_COOKIE = "XSRF-TOKEN";
    private static final String XSRF_HEADER = "X-XSRF-TOKEN";

    private final CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final JsonMapper jsonMapper;
    private final RestClient restClient;

    public ApiClient(int port, JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
        HttpClient httpClient =
                HttpClient.newBuilder().cookieHandler(cookieManager).build();
        this.restClient = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .requestInterceptor((request, body, execution) -> {
                    findXsrfToken().ifPresent(token -> request.getHeaders().set(XSRF_HEADER, token));
                    return execution.execute(request, body);
                })
                .build();
    }

    public TestResponse get(String path) {
        return exchange(HttpMethod.GET, path, null);
    }

    public TestResponse post(String path, String json) {
        return exchange(HttpMethod.POST, path, json);
    }

    /** Sends one file as multipart/form-data, like a browser form upload. */
    public TestResponse postFile(String path, String field, String fileName, byte[] content) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add(field, new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return fileName;
            }
        });
        return exchange(HttpMethod.POST, path, MediaType.MULTIPART_FORM_DATA, form);
    }

    public TestResponse put(String path, String json) {
        return exchange(HttpMethod.PUT, path, json);
    }

    public TestResponse patch(String path) {
        return exchange(HttpMethod.PATCH, path, null);
    }

    public TestResponse delete(String path) {
        return exchange(HttpMethod.DELETE, path, null);
    }

    private TestResponse exchange(HttpMethod method, String path, String json) {
        return exchange(method, path, MediaType.APPLICATION_JSON, json);
    }

    private TestResponse exchange(HttpMethod method, String path, MediaType contentType, Object body) {
        RestClient.RequestBodySpec spec = restClient.method(method).uri(path);
        if (body != null) {
            spec.contentType(contentType).body(body);
        }
        return spec.exchange((request, response) -> new TestResponse(
                response.getStatusCode(),
                response.getHeaders(),
                response.getBody().readAllBytes(),
                jsonMapper));
    }

    private Optional<String> findXsrfToken() {
        return cookieManager.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(XSRF_COOKIE))
                .map(HttpCookie::getValue)
                .findFirst();
    }
}
