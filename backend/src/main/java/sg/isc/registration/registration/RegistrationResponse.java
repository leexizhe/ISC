package sg.isc.registration.registration;

import java.time.Instant;
import java.time.LocalDate;
import sg.isc.registration.certificate.Certificate;
import sg.isc.registration.course.Course;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.session.ExamSession;

public record RegistrationResponse(
        Long id,

        // Participant
        Long participantId,
        String participantName,
        Participant.Residency residency,
        String idNumber,
        String nationality,
        String email,
        String mobile,
        String company,

        // Course
        Long courseId,
        String courseCode,
        String courseName,

        // Registration
        Registration.Status status,
        Integer attemptNo,
        String remarks,
        Registration.Result result,
        String assessorRemarks,
        Instant registeredAt,
        Instant resultRecordedAt,
        // Failed or absent, and the participant has no open registration for this course yet: the counter can offer
        // Re-register. Computed by RegistrationAssembler, so every screen applies the same rule as the service.
        boolean canReregister,

        // Exam session and certificate, when assigned / issued
        Long sessionId,
        LocalDate examDate,
        Long certificateId,
        String certNo) {

    public static RegistrationResponse from(
            Registration registration,
            Participant participant,
            Course course,
            ExamSession examSession,
            Certificate certificate,
            boolean canReregister) {
        return new RegistrationResponse(
                registration.getId(),
                participant.getId(),
                participant.getFullName(),
                participant.getResidency(),
                participant.getIdNumber(),
                participant.getNationality(),
                participant.getEmail(),
                participant.getMobile(),
                participant.getCompany(),
                course.getId(),
                course.getCode(),
                course.getName(),
                registration.getStatus(),
                registration.getAttemptNo(),
                registration.getRemarks(),
                registration.getResult(),
                registration.getAssessorRemarks(),
                registration.getRegisteredAt(),
                registration.getResultRecordedAt(),
                canReregister,
                examSession == null ? null : examSession.getId(),
                examSession == null ? null : examSession.getExamDate(),
                certificate == null ? null : certificate.getId(),
                certificate == null ? null : certificate.getCertNo());
    }
}
