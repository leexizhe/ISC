package sg.isc.registration.mail;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** One email attempt, kept so the counter can see failures and resend. */
@Entity
@Table(name = "email_log")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class EmailLog {

    // Each type has an EmailComposer bean of the same name.
    public enum Type {
        SESSION_PARTICIPANT,
        SESSION_COORDINATOR,
        ECERT,
        FAIL_REREGISTER
    }

    public enum Status {
        PENDING,
        SENT,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Type type;

    private String recipient;

    private String subject;

    @Enumerated(EnumType.STRING)
    private Status status;

    private String errorMessage;

    private Long examSessionId;

    // Null for the coordinator's roster email.
    private Long registrationId;

    private Integer attempts;

    @CreatedDate
    private Instant createdAt;

    private Instant sentAt;
}
