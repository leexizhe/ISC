package sg.isc.registration.mail;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import sg.isc.registration.certificate.Certificate;
import sg.isc.registration.course.Course;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.session.ExamSession;

/** Everything the emails of one exam session need, loaded in one read transaction. */
public record SessionMailData(
        ExamSession examSession,
        Course course,
        List<RosterEntry> roster,
        Map<Long, Certificate> certificatesByRegistrationId,
        // Only for participants with a certificate: the e-cert is the one email that shows the photo.
        Map<Long, byte[]> photosByParticipantId) {

    public record RosterEntry(Registration registration, Participant participant) {}

    public Optional<RosterEntry> findEntry(Long registrationId) {
        return roster.stream()
                .filter(entry -> entry.registration().getId().equals(registrationId))
                .findFirst();
    }

    public Optional<Certificate> findCertificate(Long registrationId) {
        return Optional.ofNullable(certificatesByRegistrationId.get(registrationId));
    }

    public Optional<byte[]> findPhoto(Long participantId) {
        return Optional.ofNullable(photosByParticipantId.get(participantId));
    }
}
