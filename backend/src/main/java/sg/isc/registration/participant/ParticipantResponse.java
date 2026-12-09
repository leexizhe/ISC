package sg.isc.registration.participant;

import java.time.LocalDate;

public record ParticipantResponse(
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

    public static ParticipantResponse from(Participant participant) {
        return new ParticipantResponse(
                participant.getId(),
                participant.getResidency(),
                participant.getFullName(),
                participant.getDateOfBirth(),
                participant.getEmail(),
                participant.getMobile(),
                participant.getCompany(),
                participant.getCocGrade(),
                participant.getCocNumber(),
                participant.getNric(),
                participant.getCitizenship(),
                participant.getPassportNo(),
                participant.getNationality(),
                participant.getPassportExpiry(),
                participant.getFin(),
                participant.getIdNumber());
    }
}
