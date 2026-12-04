package sg.isc.registration.participant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "participant")
public class Participant {

    public enum Residency {
        LOCAL("Local", "NRIC"),
        FOREIGNER("Foreigner", "passport");

        private final String label;
        private final String idDocument;

        Residency(String label, String idDocument) {
            this.label = label;
            this.idDocument = idDocument;
        }

        public String label() {
            return label;
        }

        /** The identity document candidates bring to the exam. */
        public String idDocument() {
            return idDocument;
        }
    }

    public enum Citizenship {
        SINGAPORE_CITIZEN,
        PERMANENT_RESIDENT
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Residency residency;

    /** Unique key of the identity document: {@code NRIC:S1234567D} or {@code PASSPORT:<nationality>:<number>}. */
    @Column(name = "id_key", nullable = false, unique = true, length = 120)
    private String idKey;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String mobile;

    private String company;

    @Column(name = "coc_grade")
    private String cocGrade;

    @Column(name = "coc_number")
    private String cocNumber;

    // LOCAL
    private String nric;

    @Enumerated(EnumType.STRING)
    private Citizenship citizenship;

    // FOREIGNER
    @Column(name = "passport_no")
    private String passportNo;

    private String nationality;

    @Column(name = "passport_expiry")
    private LocalDate passportExpiry;

    private String fin;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public static String idKeyForNric(String nric) {
        return "NRIC:" + nric;
    }

    public static String idKeyForPassport(String nationality, String passportNo) {
        return "PASSPORT:" + nationality.trim().toUpperCase() + ":" + passportNo.trim().toUpperCase();
    }

    /** The document number shown at the counter: NRIC for locals, passport number for foreigners. */
    public String getIdNumber() {
        return residency == Residency.LOCAL ? nric : passportNo;
    }

    public Long getId() {
        return id;
    }

    public Residency getResidency() {
        return residency;
    }

    public void setResidency(Residency residency) {
        this.residency = residency;
    }

    public String getIdKey() {
        return idKey;
    }

    public void setIdKey(String idKey) {
        this.idKey = idKey;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getCocGrade() {
        return cocGrade;
    }

    public void setCocGrade(String cocGrade) {
        this.cocGrade = cocGrade;
    }

    public String getCocNumber() {
        return cocNumber;
    }

    public void setCocNumber(String cocNumber) {
        this.cocNumber = cocNumber;
    }

    public String getNric() {
        return nric;
    }

    public void setNric(String nric) {
        this.nric = nric;
    }

    public Citizenship getCitizenship() {
        return citizenship;
    }

    public void setCitizenship(Citizenship citizenship) {
        this.citizenship = citizenship;
    }

    public String getPassportNo() {
        return passportNo;
    }

    public void setPassportNo(String passportNo) {
        this.passportNo = passportNo;
    }

    public String getNationality() {
        return nationality;
    }

    public void setNationality(String nationality) {
        this.nationality = nationality;
    }

    public LocalDate getPassportExpiry() {
        return passportExpiry;
    }

    public void setPassportExpiry(LocalDate passportExpiry) {
        this.passportExpiry = passportExpiry;
    }

    public String getFin() {
        return fin;
    }

    public void setFin(String fin) {
        this.fin = fin;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
