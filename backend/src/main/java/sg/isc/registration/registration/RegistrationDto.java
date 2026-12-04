package sg.isc.registration.registration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import sg.isc.registration.participant.Participant;

public record RegistrationDto(
        Long id,
        Long participantId,
        String participantName,
        Participant.Residency residency,
        String idNumber,
        String nationality,
        String email,
        String mobile,
        String company,
        Long courseId,
        String courseCode,
        String courseName,
        Registration.Status status,
        int attemptNo,
        String remarks,
        Registration.Result result,
        String assessorRemarks,
        LocalDateTime registeredAt,
        LocalDateTime resultRecordedAt,
        Long sessionId,
        LocalDate examDate,
        Long certificateId,
        String certNo) {}
