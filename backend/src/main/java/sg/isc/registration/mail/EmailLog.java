package sg.isc.registration.mail;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "email_log")
public class EmailLog {

    public enum Type {
        SESSION_PARTICIPANT,
        SESSION_COORDINATOR,
        ECERT,
        FAIL_REREGISTER
    }

    public enum Status {
        SENT,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Type type;

    @Column(nullable = false)
    private String recipient;

    @Column(nullable = false)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "exam_session_id")
    private Long examSessionId;

    @Column(name = "registration_id")
    private Long registrationId;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    public static EmailLog of(Type type, String recipient, Long examSessionId, Long registrationId) {
        EmailLog log = new EmailLog();
        log.type = type;
        log.recipient = recipient;
        log.examSessionId = examSessionId;
        log.registrationId = registrationId;
        return log;
    }

    public void markSent(String subject) {
        this.subject = subject;
        this.status = Status.SENT;
        this.errorMessage = null;
        this.sentAt = LocalDateTime.now();
        this.attempts++;
    }

    public void markFailed(String subject, String error) {
        this.subject = subject == null ? "(not built)" : subject;
        this.status = Status.FAILED;
        this.errorMessage = error == null ? "Unknown error" : error.substring(0, Math.min(error.length(), 1000));
        this.attempts++;
    }

    public Long getId() {
        return id;
    }

    public Type getType() {
        return type;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getSubject() {
        return subject;
    }

    public Status getStatus() {
        return status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Long getExamSessionId() {
        return examSessionId;
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public int getAttempts() {
        return attempts;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }
}
