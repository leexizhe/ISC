package sg.isc.registration.participant;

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
import java.util.Locale;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "participant")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class Participant {

    @Getter
    public enum Residency {
        LOCAL("Local", "NRIC"),
        FOREIGNER("Foreigner", "passport");

        private final String label;
        // The identity document candidates bring to the exam.
        private final String idDocument;

        Residency(String label, String idDocument) {
            this.label = label;
            this.idDocument = idDocument;
        }
    }

    public enum Citizenship {
        SINGAPORE_CITIZEN,
        PERMANENT_RESIDENT
    }

    public static final String LOCAL_NATIONALITY = "SINGAPORE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Residency residency;

    // Unique per identity document: NRIC:S1234567D or PASSPORT:<NATIONALITY>:<NUMBER>.
    private String idKey;

    private String fullName;

    private LocalDate dateOfBirth;

    private String email;

    private String mobile;

    private String company;

    private String cocGrade;

    private String cocNumber;

    // LOCAL only
    private String nric;

    @Enumerated(EnumType.STRING)
    private Citizenship citizenship;

    // FOREIGNER only
    private String passportNo;

    private String nationality;

    private LocalDate passportExpiry;

    private String fin;

    // Set while a passport photo exists (bytes in ParticipantPhoto); versions the photo URL for browser caching.
    private Instant photoUpdatedAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public static String idKeyForNric(String nric) {
        return "NRIC:" + nric;
    }

    public static String idKeyForPassport(String nationality, String passportNo) {
        return "PASSPORT:" + nationality.trim().toUpperCase(Locale.ROOT) + ":"
                + passportNo.trim().toUpperCase(Locale.ROOT);
    }

    // The document number shown at the counter: NRIC for locals, passport number for foreigners.
    public String getIdNumber() {
        return switch (residency) {
            case LOCAL -> nric;
            case FOREIGNER -> passportNo;
        };
    }
}
