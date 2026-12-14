package sg.isc.registration.certificate;

import java.time.LocalDate;
import sg.isc.registration.core.SingaporeIdValidator;
import sg.isc.registration.course.Course;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.session.ExamSession;

/** Everything printed on an e-certificate. */
public record CertificateView(
        String certNo,
        String participantName,
        String maskedId,
        String courseCode,
        String courseName,
        LocalDate assessmentDate,
        LocalDate issueDate,
        LocalDate expiryDate,
        // Normalised passport photo JPEG, or null: the certificate is then drawn without one.
        byte[] photo) {

    public static CertificateView from(
            Certificate certificate, Participant participant, Course course, ExamSession examSession, byte[] photo) {
        return new CertificateView(
                certificate.getCertNo(),
                participant.getFullName(),
                SingaporeIdValidator.mask(participant.getIdNumber()),
                course.getCode(),
                course.getName(),
                examSession != null ? examSession.getExamDate() : certificate.getIssueDate(),
                certificate.getIssueDate(),
                certificate.getExpiryDate(),
                photo);
    }
}
