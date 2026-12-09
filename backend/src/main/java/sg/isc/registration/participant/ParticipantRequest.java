package sg.isc.registration.participant;

import static sg.isc.registration.participant.Participant.Residency.FOREIGNER;
import static sg.isc.registration.participant.Participant.Residency.LOCAL;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.util.StringUtils;
import sg.isc.registration.core.SingaporeIdValidator;

/**
 * Particulars captured at the counter. Residency-specific rules are the {@code is...Valid()} methods; a violation is
 * reported on the property {@code <field>Valid} (e.g. {@code nricValid}).
 */
public record ParticipantRequest(
        // Common
        @NotNull Participant.Residency residency,
        @NotBlank @Size(max = 150) String fullName,
        @NotNull @Past LocalDate dateOfBirth,
        @NotBlank @Email @Size(max = 150) String email,

        @NotBlank @Pattern(regexp = "^\\+?[0-9 ()-]{8,20}$", message = "must be a valid phone number")
        String mobile,

        @Size(max = 150) String company,
        @Size(max = 80) String cocGrade,
        @Size(max = 60) String cocNumber,

        // LOCAL
        String nric,
        Participant.Citizenship citizenship,

        // FOREIGNER
        @Size(max = 30) String passportNo,
        @Size(max = 60) String nationality,
        LocalDate passportExpiry,
        String fin) {

    private static final java.util.regex.Pattern PASSPORT_FORMAT =
            java.util.regex.Pattern.compile("^[A-Za-z0-9]{5,20}$");

    @AssertTrue(message = "Enter a valid NRIC (e.g. S1234567D)")
    public boolean isNricValid() {
        return residency != LOCAL || SingaporeIdValidator.isValidNric(nric);
    }

    @AssertTrue(message = "Select Singapore Citizen or PR")
    public boolean isCitizenshipValid() {
        return residency != LOCAL || citizenship != null;
    }

    @AssertTrue(message = "Enter a valid passport number (5-20 letters/digits)")
    public boolean isPassportNoValid() {
        return residency != FOREIGNER
                || (passportNo != null
                        && PASSPORT_FORMAT.matcher(passportNo.trim()).matches());
    }

    @AssertTrue(message = "Nationality is required")
    public boolean isNationalityValid() {
        return residency != FOREIGNER || StringUtils.hasText(nationality);
    }

    // Whether the passport has expired depends on today, so that check lives in ParticipantService.
    @AssertTrue(message = "Passport expiry date is required")
    public boolean isPassportExpiryValid() {
        return residency != FOREIGNER || passportExpiry != null;
    }

    @AssertTrue(message = "Enter a valid FIN (e.g. F1234567N) or leave blank")
    public boolean isFinValid() {
        return residency != FOREIGNER || !StringUtils.hasText(fin) || SingaporeIdValidator.isValidFin(fin);
    }

    public String toIdKey() {
        return switch (residency) {
            case LOCAL -> Participant.idKeyForNric(SingaporeIdValidator.normalise(nric));
            case FOREIGNER -> Participant.idKeyForPassport(nationality, passportNo);
        };
    }
}
