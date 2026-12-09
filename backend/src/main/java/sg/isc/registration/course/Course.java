package sg.isc.registration.course;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "course")
@Getter
@Setter
public class Course {

    @Getter
    public enum Variant {
        NEW("New"),
        REFRESHER("Refresher"),
        RENEWAL("Renewal");

        private final String description;

        Variant(String description) {
            this.description = description;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;

    private String name;

    private String category;

    @Enumerated(EnumType.STRING)
    private Variant variant;

    private BigDecimal durationDays;

    private BigDecimal feeSgd;

    // 0 = the certificate never expires; see hasCertificateExpiry().
    private Integer certValidityYears;

    private String targetAudience;

    private Boolean active;

    public boolean hasCertificateExpiry() {
        return certValidityYears != null && certValidityYears > 0;
    }
}
