package sg.isc.registration.mail;

import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;
import sg.isc.registration.certificate.Certificate;
import sg.isc.registration.certificate.CertificatePdfService;
import sg.isc.registration.certificate.CertificateRepository;
import sg.isc.registration.common.BusinessException;
import sg.isc.registration.common.IscProperties;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.participant.SingaporeIdValidator;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.registration.RegistrationRepository;
import sg.isc.registration.session.ExamSession;
import sg.isc.registration.session.ExamSessionRepository;

/** Builds, sends and logs every email. Each send is recorded in {@link EmailLog} so the counter can resend. */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final JavaMailSender sender;
    private final ITemplateEngine templates;
    private final IscProperties props;
    private final EmailLogRepository emailLogs;
    private final ExamSessionRepository sessions;
    private final RegistrationRepository registrations;
    private final CertificateRepository certificates;
    private final CertificatePdfService pdf;

    public MailService(
            JavaMailSender sender,
            ITemplateEngine templates,
            IscProperties props,
            EmailLogRepository emailLogs,
            ExamSessionRepository sessions,
            RegistrationRepository registrations,
            CertificateRepository certificates,
            CertificatePdfService pdf) {
        this.sender = sender;
        this.templates = templates;
        this.props = props;
        this.emailLogs = emailLogs;
        this.sessions = sessions;
        this.registrations = registrations;
        this.certificates = certificates;
        this.pdf = pdf;
    }

    record Attachment(String filename, String contentType, byte[] data) {}

    record Message(String subject, String html, List<Attachment> attachments) {}

    /** One line of the coordinator's roster, used by both the HTML template and the CSV attachment. */
    public record RosterRow(
            int no,
            String name,
            String id,
            String residency,
            String nationality,
            String company,
            String mobile,
            int attempt) {

        static final String CSV_HEADER = "No,Name,ID (masked),Residency,Nationality,Company,Mobile,Attempt";

        String csvLine() {
            return Stream.of(no, name, id, residency, nationality, company, mobile, attempt)
                    .map(MailService::csv)
                    .collect(Collectors.joining(","));
        }
    }

    @Transactional
    public void sendSessionNotifications(Long sessionId) {
        ExamSession s = session(sessionId);
        List<Registration> roster = roster(sessionId);
        for (Registration r : roster) {
            send(EmailLog.Type.SESSION_PARTICIPANT, s, r, roster, null);
        }
        send(EmailLog.Type.SESSION_COORDINATOR, s, null, roster, null);
    }

    @Transactional
    public void sendResults(Long sessionId) {
        ExamSession s = session(sessionId);
        List<Registration> roster = roster(sessionId);
        Map<Long, Certificate> certs = certificates
                .findByRegistrationIdIn(roster.stream().map(Registration::getId).toList())
                .stream()
                .collect(Collectors.toMap(c -> c.getRegistration().getId(), Function.identity()));
        for (Registration r : roster) {
            switch (r.getStatus()) {
                case PASSED -> send(EmailLog.Type.ECERT, s, r, roster, certs.get(r.getId()));
                case FAILED, ABSENT -> send(EmailLog.Type.FAIL_REREGISTER, s, r, roster, null);
                default -> log.warn("Registration {} has unexpected status {} after release", r.getId(), r.getStatus());
            }
        }
    }

    /** Rebuilds the message from current data and sends it again, updating the same log entry. */
    @Transactional
    public EmailLog resend(Long emailLogId) {
        EmailLog entry = emailLogs.findById(emailLogId)
                .orElseThrow(() -> BusinessException.notFound("Email", emailLogId));
        EmailLog.Type type = entry.getType();
        ExamSession s = session(entry.getExamSessionId());
        Registration r = entry.getRegistrationId() == null
                ? null
                : registrations.findWithDetails(entry.getRegistrationId())
                        .orElseThrow(() -> BusinessException.notFound("Registration", entry.getRegistrationId()));
        List<Registration> roster = type == EmailLog.Type.SESSION_COORDINATOR ? roster(s.getId()) : List.of();
        Certificate cert = type == EmailLog.Type.ECERT
                ? certificates.findByRegistrationId(r.getId())
                        .orElseThrow(() -> new IllegalStateException("No certificate for registration " + r.getId()))
                : null;
        entry.setRecipient(recipient(type, s, r));
        deliver(entry, () -> build(type, s, r, roster, cert));
        return entry;
    }

    private void send(EmailLog.Type type, ExamSession s, Registration r, List<Registration> roster, Certificate cert) {
        EmailLog entry = EmailLog.of(type, recipient(type, s, r), s.getId(), r == null ? null : r.getId());
        deliver(entry, () -> build(type, s, r, roster, cert));
    }

    private static String recipient(EmailLog.Type type, ExamSession s, Registration r) {
        return type == EmailLog.Type.SESSION_COORDINATOR ? s.getCoordinatorEmail() : r.getParticipant().getEmail();
    }

    private Message build(
            EmailLog.Type type, ExamSession s, Registration r, List<Registration> roster, Certificate cert) {
        return switch (type) {
            case SESSION_PARTICIPANT -> participantMessage(s, r);
            case SESSION_COORDINATOR -> coordinatorMessage(s, roster);
            case ECERT -> ecertMessage(r, cert);
            case FAIL_REREGISTER -> failMessage(s, r);
        };
    }

    private void deliver(EmailLog entry, Supplier<Message> builder) {
        Message msg = null;
        try {
            msg = builder.get();
            MimeMessage mime = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            helper.setFrom(props.mail().from(), props.mail().fromName());
            helper.setTo(entry.getRecipient());
            helper.setSubject(msg.subject());
            helper.setText(msg.html(), true);
            for (Attachment a : msg.attachments()) {
                helper.addAttachment(a.filename(), new ByteArrayResource(a.data()), a.contentType());
            }
            sender.send(mime);
            entry.markSent(msg.subject());
        } catch (Exception e) {
            log.warn("Failed to send {} email to {}", entry.getType(), entry.getRecipient(), e);
            entry.markFailed(msg == null ? null : msg.subject(), e.getMessage());
        }
        emailLogs.save(entry);
    }

    private Message participantMessage(ExamSession s, Registration r) {
        Context ctx = sessionContext(s, r.getParticipant().getFullName());
        ctx.setVariable("reportTime", TIME.format(s.getStartTime().minusMinutes(30)));
        ctx.setVariable("idDocument", r.getParticipant().getResidency().idDocument());
        ctx.setVariable("attemptNo", r.getAttemptNo());
        String subject = "[ISC] Exam Notification: " + s.getCourse().getName() + " on " + DATE.format(s.getExamDate());
        return new Message(subject, templates.process("mail/session-participant", ctx), List.of());
    }

    private Message coordinatorMessage(ExamSession s, List<Registration> roster) {
        List<RosterRow> rows = new ArrayList<>();
        for (Registration r : roster) {
            Participant p = r.getParticipant();
            rows.add(new RosterRow(
                    rows.size() + 1,
                    p.getFullName(),
                    SingaporeIdValidator.mask(p.getIdNumber()),
                    p.getResidency().label(),
                    nullToEmpty(p.getNationality()),
                    nullToEmpty(p.getCompany()),
                    p.getMobile(),
                    r.getAttemptNo()));
        }
        Context ctx = sessionContext(s, s.getCoordinatorName());
        ctx.setVariable("capacity", s.getCapacity());
        ctx.setVariable("rows", rows);
        String subject = "[ISC] Candidate Roster: " + s.getCourse().getCode() + " on " + DATE.format(s.getExamDate())
                + " (" + rows.size() + " candidates)";
        Attachment csv = new Attachment(
                "roster-" + s.getCourse().getCode() + "-" + s.getExamDate() + ".csv",
                "text/csv",
                rosterCsv(rows).getBytes(StandardCharsets.UTF_8));
        return new Message(subject, templates.process("mail/session-coordinator", ctx), List.of(csv));
    }

    private Message ecertMessage(Registration r, Certificate c) {
        if (c == null) {
            throw new IllegalStateException("No certificate for registration " + r.getId());
        }
        Context ctx = baseContext(r.getParticipant().getFullName());
        ctx.setVariable("courseName", r.getCourse().getName());
        ctx.setVariable("certNo", c.getCertNo());
        ctx.setVariable("issueDate", DATE.format(c.getIssueDate()));
        ctx.setVariable("expiryDate", c.getExpiryDate() == null ? null : DATE.format(c.getExpiryDate()));
        String subject = "[ISC] Congratulations - E-Certificate for " + r.getCourse().getName();
        Attachment pdfFile = new Attachment(
                c.getCertNo() + ".pdf", "application/pdf", pdf.render(CertificatePdfService.CertificateView.of(c)));
        return new Message(subject, templates.process("mail/ecert", ctx), List.of(pdfFile));
    }

    private Message failMessage(ExamSession s, Registration r) {
        Context ctx = baseContext(r.getParticipant().getFullName());
        ctx.setVariable("courseName", r.getCourse().getName());
        ctx.setVariable("examDate", DATE.format(s.getExamDate()));
        ctx.setVariable("absent", r.getStatus() == Registration.Status.ABSENT);
        ctx.setVariable("assessorRemarks", r.getAssessorRemarks());
        ctx.setVariable("idDocument", r.getParticipant().getResidency().idDocument());
        String subject = "[ISC] Assessment Result: " + r.getCourse().getName() + " - Please Register for the Next Exam";
        return new Message(subject, templates.process("mail/fail-reregister", ctx), List.of());
    }

    private Context baseContext(String recipientName) {
        Context ctx = new Context(Locale.ENGLISH);
        ctx.setVariable("recipientName", recipientName);
        ctx.setVariable("centre", props.centre());
        return ctx;
    }

    private Context sessionContext(ExamSession s, String recipientName) {
        Context ctx = baseContext(recipientName);
        ctx.setVariable("courseName", s.getCourse().getName());
        ctx.setVariable("courseCode", s.getCourse().getCode());
        ctx.setVariable("examDate", DATE.format(s.getExamDate()));
        ctx.setVariable("startTime", TIME.format(s.getStartTime()));
        ctx.setVariable("venue", s.getVenue());
        return ctx;
    }

    static String rosterCsv(List<RosterRow> rows) {
        StringBuilder sb = new StringBuilder(RosterRow.CSV_HEADER).append("\r\n");
        rows.forEach(row -> sb.append(row.csvLine()).append("\r\n"));
        return sb.toString();
    }

    private static String csv(Object value) {
        String s = String.valueOf(value);
        // Neutralise spreadsheet formula injection and quote every field.
        if (!s.isEmpty() && "=+-@".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private ExamSession session(Long id) {
        return sessions.findWithCourse(id).orElseThrow(() -> BusinessException.notFound("Exam session", id));
    }

    private List<Registration> roster(Long sessionId) {
        return registrations.findByExamSessionIdOrderByParticipantFullName(sessionId);
    }
}
