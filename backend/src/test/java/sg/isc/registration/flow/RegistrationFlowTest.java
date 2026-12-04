package sg.isc.registration.flow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
class RegistrationFlowTest {

    private static final RequestPostProcessor COUNTER = user("counter").roles("COUNTER");

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JavaMailSender mailSender;

    final List<MimeMessage> sent = Collections.synchronizedList(new ArrayList<>());

    @BeforeEach
    void captureMail() {
        sent.clear();
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
        Mockito.doAnswer(i -> sent.add(i.getArgument(0))).when(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void apiRequiresLogin() throws Exception {
        mvc.perform(get("/api/registrations")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithSeededCounterAccount() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"counter\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Test Counter"));
        mvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"counter\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsInvalidNric() throws Exception {
        mvc.perform(json(post("/api/registrations"), registerLocal("S1234567A", pfscId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['participant.nric']").exists());
    }

    @Test
    void registerGroupNotifyReleaseAndReregister() throws Exception {
        long courseId = pfscId();

        long localReg = id(mvc.perform(json(post("/api/registrations"), registerLocal("T1234567J", courseId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attemptNo").value(1))
                .andReturn()
                .getResponse()
                .getContentAsString());

        long foreignReg = id(mvc.perform(json(post("/api/registrations"), registerForeigner("E7788990", courseId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.residency").value("FOREIGNER"))
                .andReturn()
                .getResponse()
                .getContentAsString());

        // Duplicate open registration for the same course is refused.
        mvc.perform(json(post("/api/registrations"), registerLocal("T1234567J", courseId)))
                .andExpect(status().isConflict());

        String today = LocalDate.now().toString();
        String createSession = """
                {"courseId": %d, "registrationIds": [%d, %d],
                 "session": {"examDate": "%s", "startTime": "09:00", "venue": "ISC Full Mission Shiphandling Simulator",
                             "coordinatorName": "Capt Lim", "coordinatorEmail": "coordinator@isc.local", "capacity": 8}}
                """.formatted(courseId, localReg, foreignReg, today);
        long sessionId = JsonPath.<Integer>read(
                        mvc.perform(json(post("/api/sessions"), createSession))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.registrations.length()").value(2))
                                .andExpect(jsonPath("$.registrations[0].status").value("SCHEDULED"))
                                .andReturn()
                                .getResponse()
                                .getContentAsString(),
                        "$.session.id")
                .longValue();

        mvc.perform(json(post("/api/sessions/" + sessionId + "/notify"), ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.status").value("NOTIFIED"));
        verify(mailSender, timeout(5000).times(3)).send(any(MimeMessage.class));
        assertThat(sent).extracting(MimeMessage::getSubject)
                .anyMatch(s -> s.startsWith("[ISC] Candidate Roster"))
                .filteredOn(s -> s.startsWith("[ISC] Exam Notification"))
                .hasSize(2);

        // Release is blocked until every participant has a result.
        mvc.perform(json(post("/api/sessions/" + sessionId + "/release"), "")).andExpect(status().isUnprocessableContent());

        String results = """
                {"results": [{"registrationId": %d, "result": "PASS"},
                             {"registrationId": %d, "result": "FAIL", "remarks": "Collision regulations"}]}
                """.formatted(localReg, foreignReg);
        mvc.perform(json(put("/api/sessions/" + sessionId + "/results"), results)).andExpect(status().isOk());

        sent.clear();
        mvc.perform(json(post("/api/sessions/" + sessionId + "/release"), ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.status").value("RESULTS_RELEASED"));
        verify(mailSender, timeout(5000).times(5)).send(any(MimeMessage.class));

        MimeMessage ecert = sent.stream()
                .filter(m -> subject(m).contains("E-Certificate"))
                .findFirst()
                .orElseThrow();
        Multipart parts = (Multipart) ecert.getContent();
        assertThat(parts.getCount()).isGreaterThanOrEqualTo(2);
        assertThat(sent).extracting(RegistrationFlowTest::subject).anyMatch(s -> s.contains("Register for the Next Exam"));

        String detail = mvc.perform(get("/api/sessions/" + sessionId).with(COUNTER))
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<Integer> certIds = JsonPath.read(detail, "$.registrations[?(@.id == " + localReg + ")].certificateId");
        Integer certId = certIds.getFirst();
        assertThat(certId).isNotNull();
        mvc.perform(get("/api/certificates/" + certId + "/pdf").with(COUNTER))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getContentAsByteArray())
                        .startsWith("%PDF".getBytes()));

        mvc.perform(json(post("/api/registrations/" + foreignReg + "/reregister"), ""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attemptNo").value(2));
        mvc.perform(json(post("/api/registrations/" + localReg + "/reregister"), ""))
                .andExpect(status().isUnprocessableContent());
    }

    private long pfscId() throws Exception {
        String courses = mvc.perform(get("/api/courses").with(COUNTER)).andReturn().getResponse().getContentAsString();
        return JsonPath.<List<Integer>>read(courses, "$[?(@.code == 'PFSC')].id").getFirst();
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.with(COUNTER).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static long id(String body) {
        return JsonPath.<Integer>read(body, "$.id").longValue();
    }

    private static String subject(MimeMessage m) {
        try {
            return m.getSubject();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String registerLocal(String nric, long courseId) {
        return """
                {"courseId": %d, "participant": {"residency": "LOCAL", "fullName": "Tan Ah Kow",
                 "dateOfBirth": "1980-05-01", "email": "tan@example.com", "mobile": "+65 9123 4567",
                 "company": "Harbour Ferries Pte Ltd", "nric": "%s", "citizenship": "SINGAPORE_CITIZEN"}}
                """.formatted(courseId, nric);
    }

    private static String registerForeigner(String passport, long courseId) {
        return """
                {"courseId": %d, "participant": {"residency": "FOREIGNER", "fullName": "Rajesh Kumar",
                 "dateOfBirth": "1985-09-12", "email": "rajesh@example.com", "mobile": "+65 8123 4567",
                 "passportNo": "%s", "nationality": "India", "passportExpiry": "%s", "fin": "G1234567X"}}
                """.formatted(courseId, passport, LocalDate.now().plusYears(3));
    }
}
