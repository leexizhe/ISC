package sg.isc.registration.course;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "course")
public class Course {

    public enum Variant {
        NEW,
        REFRESHER,
        RENEWAL
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Variant variant;

    @Column(name = "duration_days", nullable = false)
    private BigDecimal durationDays;

    @Column(name = "fee_sgd", nullable = false)
    private BigDecimal feeSgd;

    /** 0 means the certificate does not expire. */
    @Column(name = "cert_validity_years", nullable = false)
    private int certValidityYears;

    @Column(name = "target_audience")
    private String targetAudience;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Variant getVariant() {
        return variant;
    }

    public void setVariant(Variant variant) {
        this.variant = variant;
    }

    public BigDecimal getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(BigDecimal durationDays) {
        this.durationDays = durationDays;
    }

    public BigDecimal getFeeSgd() {
        return feeSgd;
    }

    public void setFeeSgd(BigDecimal feeSgd) {
        this.feeSgd = feeSgd;
    }

    public int getCertValidityYears() {
        return certValidityYears;
    }

    public void setCertValidityYears(int certValidityYears) {
        this.certValidityYears = certValidityYears;
    }

    public String getTargetAudience() {
        return targetAudience;
    }

    public void setTargetAudience(String targetAudience) {
        this.targetAudience = targetAudience;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
