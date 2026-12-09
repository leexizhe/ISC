package sg.isc.registration.certificate;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "certificate")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // One certificate per registration (unique index uk_certificate_registration).
    private Long registrationId;

    private String certNo;

    private LocalDate issueDate;

    // Null when the course certificate does not expire.
    private LocalDate expiryDate;

    @CreatedDate
    private Instant createdAt;
}
