package sg.isc.registration.participant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public final class ParticipantDtos {

    private ParticipantDtos() {}

    /** Particulars captured at the counter. Residency-specific fields are checked by {@link ValidParticipant}. */
    @ValidParticipant
    public record ParticipantInput(
            @NotNull Participant.Residency residency,
            @NotBlank @Size(max = 150) String fullName,
            @NotNull @Past LocalDate dateOfBirth,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Pattern(regexp = "^\\+?[0-9 ()-]{8,20}$", message = "must be a valid phone number") String mobile,
            @Size(max = 150) String company,
            @Size(max = 80) String cocGrade,
            @Size(max = 60) String cocNumber,
            String nric,
            Participant.Citizenship citizenship,
            String passportNo,
            @Size(max = 60) String nationality,
            LocalDate passportExpiry,
            String fin) {}

    public record ParticipantDto(
            Long id,
            Participant.Residency residency,
            String fullName,
            LocalDate dateOfBirth,
            String email,
            String mobile,
            String company,
            String cocGrade,
            String cocNumber,
            String nric,
            Participant.Citizenship citizenship,
            String passportNo,
            String nationality,
            LocalDate passportExpiry,
            String fin,
            String idNumber) {

        public static ParticipantDto from(Participant p) {
            return new ParticipantDto(
                    p.getId(),
                    p.getResidency(),
                    p.getFullName(),
                    p.getDateOfBirth(),
                    p.getEmail(),
                    p.getMobile(),
                    p.getCompany(),
                    p.getCocGrade(),
                    p.getCocNumber(),
                    p.getNric(),
                    p.getCitizenship(),
                    p.getPassportNo(),
                    p.getNationality(),
                    p.getPassportExpiry(),
                    p.getFin(),
                    p.getIdNumber());
        }
    }
}
