package sg.isc.registration.session;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** A group of candidates sitting the same course assessment on the same date. */
@Entity
@Table(name = "exam_session")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class ExamSession {

    public enum Status {
        PLANNED,
        NOTIFIED,
        RESULTS_RELEASED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long courseId;

    private LocalDate examDate;

    private LocalTime startTime;

    private String venue;

    private String coordinatorName;

    private String coordinatorEmail;

    private Integer capacity;

    @Enumerated(EnumType.STRING)
    private Status status;

    private Instant notifiedAt;

    private Instant resultsReleasedAt;

    @CreatedDate
    private Instant createdAt;

    // Every change claims the row by bumping this in a conditional UPDATE (see ExamSessionRepository).
    private Integer version;
}
