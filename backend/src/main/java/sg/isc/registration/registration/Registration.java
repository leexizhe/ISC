package sg.isc.registration.registration;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "registration")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class Registration {

    public enum Status {
        PENDING,
        SCHEDULED,
        PASSED,
        FAILED,
        ABSENT,
        CANCELLED;

        // At most one open registration per participant and course (enforced by a unique index too).
        public static final Set<Status> OPEN = EnumSet.of(PENDING, SCHEDULED);

        // Results that invite the participant back. Re-registering also needs no open registration for the course.
        public static final Set<Status> REREGISTRABLE = EnumSet.of(FAILED, ABSENT);
    }

    @Getter
    public enum Result {
        PASS(Status.PASSED),
        FAIL(Status.FAILED),
        ABSENT(Status.ABSENT);

        // The registration status this result becomes when the session's results are released.
        private final Status finalStatus;

        Result(Status finalStatus) {
            this.finalStatus = finalStatus;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long participantId;

    private Long courseId;

    private Long examSessionId;

    @Enumerated(EnumType.STRING)
    private Status status;

    private Integer attemptNo;

    private String remarks;

    @Enumerated(EnumType.STRING)
    private Result result;

    private String assessorRemarks;

    @CreatedDate
    private Instant registeredAt;

    private Instant resultRecordedAt;

    // Bumped by every conditional UPDATE in RegistrationRepository.
    private Integer version;
}
