package sg.isc.registration.mail;

import static sg.isc.registration.common.ErrorCode.EMAIL_NOT_FOUND;
import static sg.isc.registration.common.ErrorCode.EMAIL_RESEND_IN_PROGRESS;
import static sg.isc.registration.common.ErrorCode.REGISTRATION_NOT_IN_SESSION;
import static sg.isc.registration.mail.EmailLog.Status.FAILED;
import static sg.isc.registration.mail.EmailLog.Status.PENDING;
import static sg.isc.registration.mail.EmailLog.Status.SENT;
import static sg.isc.registration.mail.EmailLog.Type.ECERT;
import static sg.isc.registration.mail.EmailLog.Type.FAIL_REREGISTER;
import static sg.isc.registration.mail.EmailLog.Type.SESSION_COORDINATOR;
import static sg.isc.registration.mail.EmailLog.Type.SESSION_PARTICIPANT;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.annotation.PostConstruct;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Collection;
import java.util.Map;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Sort;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sg.isc.registration.common.IscProperties;
import sg.isc.registration.common.PageQuery;
import sg.isc.registration.common.PageResponse;
import sg.isc.registration.registration.Registration;

/**
 * Sends and logs every email. Each one is logged PENDING, sent over SMTP outside any transaction, then marked SENT or
 * FAILED with a conditional update, so the counter can see failures and resend.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private static final String EMAIL_SEND_METRIC = "isc.email.send";
    private static final String COMPOSING_SUBJECT = "(composing)";
    private static final String NOT_BUILT_SUBJECT = "(not built)";
    private static final String UNKNOWN_ERROR = "Unknown error";
    private static final String INTERRUPTED_ERROR = "Interrupted before sending completed (application restarted)";
    private static final int MAX_ERROR_LENGTH = 1000;
    private static final int INITIAL_ATTEMPTS = 0;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final EmailLogRepository emailLogRepository;
    private final SessionMailDataLoader sessionMailDataLoader;
    // Keyed by bean name, which is the EmailLog.Type name.
    private final Map<String, EmailComposer> emailComposers;
    private final JavaMailSender mailSender;
    private final IscProperties iscProperties;
    private final MeterRegistry meterRegistry;
    private final Clock clock;

    /** Sends run in this process only, so a PENDING row left by a previous run was interrupted: let it be resent. */
    @EventListener(ApplicationReadyEvent.class)
    public void failInterruptedEmails() {
        int interrupted = emailLogRepository.markInterrupted(INTERRUPTED_ERROR, PENDING, FAILED);
        if (interrupted > 0) {
            log.warn("Interrupted emails marked failed count={}", interrupted);
        }
    }

    @PostConstruct
    void validateComposers() {
        for (EmailLog.Type type : EmailLog.Type.values()) {
            getComposer(type);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<EmailLogResponse> list(EmailLog.Status status, Long examSessionId, PageQuery pageQuery) {
        return PageResponse.from(
                emailLogRepository.search(status, examSessionId, pageQuery.toPageable(NEWEST_FIRST)),
                emailLogs -> emailLogs.stream().map(EmailLogResponse::from).toList());
    }

    /** One notification per participant, then the roster to the coordinator. */
    public void sendSessionNotifications(Long examSessionId) {
        SessionMailData data = sessionMailDataLoader.load(examSessionId);
        data.roster().forEach(entry -> send(SESSION_PARTICIPANT, data, entry));
        send(SESSION_COORDINATOR, data, null);
    }

    /**
     * The exam notice to each added participant only, and the updated roster to the coordinator. Mail goes out after
     * commit, so an added registration may already have been removed again: with none left, the roster is unchanged and
     * nothing is sent.
     */
    public void sendAddedParticipantNotifications(Long examSessionId, Collection<Long> registrationIds) {
        SessionMailData data = sessionMailDataLoader.load(examSessionId);
        var added = data.roster().stream()
                .filter(entry -> registrationIds.contains(entry.registration().getId()))
                .toList();
        if (added.isEmpty()) {
            log.info("Added registrations no longer in session examSessionId={}", examSessionId);
            return;
        }
        added.forEach(entry -> send(SESSION_PARTICIPANT, data, entry));
        send(SESSION_COORDINATOR, data, null);
    }

    /** An e-cert to each candidate who passed; a re-register invitation to each who failed or was absent. */
    public void sendResults(Long examSessionId) {
        SessionMailData data = sessionMailDataLoader.load(examSessionId);
        for (SessionMailData.RosterEntry entry : data.roster()) {
            Registration registration = entry.registration();
            switch (registration.getStatus()) {
                case PASSED -> send(ECERT, data, entry);
                case FAILED, ABSENT -> send(FAIL_REREGISTER, data, entry);
                case PENDING, SCHEDULED, CANCELLED ->
                    log.warn(
                            "Unexpected status after release registrationId={} status={}",
                            registration.getId(),
                            registration.getStatus());
            }
        }
    }

    /** Rebuilds the email from current data and sends it again, updating the same log entry. */
    public EmailLogResponse resend(Long emailLogId) {
        EmailLog emailLog = getEmailLog(emailLogId);
        SessionMailData data = sessionMailDataLoader.load(emailLog.getExamSessionId());
        SessionMailData.RosterEntry entry = emailLog.getRegistrationId() == null ? null : getEntry(data, emailLog);
        EmailComposer composer = getComposer(emailLog.getType());
        String recipient = composer.recipient(data, entry);

        if (emailLogRepository.markPendingForResend(emailLogId, recipient, PENDING) != 1) {
            log.warn("Resend rejected, already sending emailLogId={}", emailLogId);
            throw new EmailException("This email is already being sent", EMAIL_RESEND_IN_PROGRESS);
        }
        deliver(emailLogId, emailLog.getType(), recipient, () -> composer.compose(data, entry));
        return EmailLogResponse.from(getEmailLog(emailLogId));
    }

    private void send(EmailLog.Type type, SessionMailData data, SessionMailData.RosterEntry entry) {
        EmailComposer composer = getComposer(type);
        String recipient = composer.recipient(data, entry);
        EmailLog emailLog = emailLogRepository.save(buildEmailLog(type, recipient, data, entry));
        deliver(emailLog.getId(), type, recipient, () -> composer.compose(data, entry));
    }

    private void deliver(Long emailLogId, EmailLog.Type type, String recipient, Supplier<EmailMessage> composer) {
        Timer.Sample sample = Timer.start(meterRegistry);
        String subject = NOT_BUILT_SUBJECT;
        try {
            EmailMessage message = composer.get();
            subject = message.subject();
            mailSender.send(buildMimeMessage(recipient, message));
        } catch (MessagingException | UnsupportedEncodingException | RuntimeException ex) {
            emailLogRepository.markFailed(emailLogId, subject, buildErrorMessage(ex), PENDING, FAILED);
            sample.stop(meterRegistry.timer(EMAIL_SEND_METRIC, "type", type.name(), "outcome", "failed"));
            log.warn("Email failed emailLogId={} type={}", emailLogId, type, ex);
            return;
        }
        // Outside the try: the email is already delivered, so a failure here must not record it as FAILED.
        emailLogRepository.markSent(emailLogId, subject, clock.instant(), PENDING, SENT);
        sample.stop(meterRegistry.timer(EMAIL_SEND_METRIC, "type", type.name(), "outcome", "sent"));
        log.info("Email sent emailLogId={} type={}", emailLogId, type);
    }

    private MimeMessage buildMimeMessage(String recipient, EmailMessage message)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
        helper.setFrom(iscProperties.mail().from(), iscProperties.mail().fromName());
        helper.setTo(recipient);
        helper.setSubject(message.subject());
        helper.setText(message.html(), true);
        for (EmailMessage.Attachment attachment : message.attachments()) {
            helper.addAttachment(
                    attachment.fileName(), new ByteArrayResource(attachment.content()), attachment.contentType());
        }
        return mimeMessage;
    }

    private EmailComposer getComposer(EmailLog.Type type) {
        EmailComposer composer = emailComposers.get(type.name());
        if (composer == null) {
            throw new IllegalStateException("No EmailComposer bean named " + type.name());
        }
        return composer;
    }

    private EmailLog getEmailLog(Long emailLogId) {
        return emailLogRepository
                .findById(emailLogId)
                .orElseThrow(() -> new EmailException("Email not found: " + emailLogId, EMAIL_NOT_FOUND));
    }

    private static SessionMailData.RosterEntry getEntry(SessionMailData data, EmailLog emailLog) {
        return data.findEntry(emailLog.getRegistrationId())
                .orElseThrow(() -> new EmailException(
                        "Registration " + emailLog.getRegistrationId() + " is no longer in this session",
                        REGISTRATION_NOT_IN_SESSION));
    }

    private static EmailLog buildEmailLog(
            EmailLog.Type type, String recipient, SessionMailData data, SessionMailData.RosterEntry entry) {
        EmailLog emailLog = new EmailLog();
        emailLog.setType(type);
        emailLog.setRecipient(recipient);
        emailLog.setSubject(COMPOSING_SUBJECT);
        emailLog.setStatus(PENDING);
        emailLog.setExamSessionId(data.examSession().getId());
        emailLog.setRegistrationId(entry == null ? null : entry.registration().getId());
        emailLog.setAttempts(INITIAL_ATTEMPTS);
        return emailLog;
    }

    private static String buildErrorMessage(Exception ex) {
        String message = ex.getMessage() == null ? UNKNOWN_ERROR : ex.getMessage();
        return message.substring(0, Math.min(message.length(), MAX_ERROR_LENGTH));
    }
}
