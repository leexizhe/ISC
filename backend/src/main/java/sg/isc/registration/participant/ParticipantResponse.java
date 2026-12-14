package sg.isc.registration.participant;

import static sg.isc.registration.common.ApiPaths.API_V1;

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
        String idNumber,
        // Null without a photo; the ?v= part changes on each upload, so the browser can cache each version forever.
        String photoUrl) {

    private static final String PHOTO_URL = API_V1 + "/participants/%d/photo?v=%d";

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
                participant.getIdNumber(),
                participant.getPhotoUpdatedAt() == null
                        ? null
                        : PHOTO_URL.formatted(
                                participant.getId(),
                                participant.getPhotoUpdatedAt().toEpochMilli()));
    }
}
