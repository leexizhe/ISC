package sg.isc.registration.registration;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sg.isc.registration.certificate.Certificate;
import sg.isc.registration.certificate.CertificateRepository;
import sg.isc.registration.course.Course;
import sg.isc.registration.course.CourseRepository;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.participant.ParticipantRepository;
import sg.isc.registration.registration.RegistrationRepository.ParticipantCourse;
import sg.isc.registration.session.ExamSession;
import sg.isc.registration.session.ExamSessionRepository;

/**
 * Builds registration responses, batch-loading participants, courses, sessions and certificates by id, plus one query
 * for open registrations to work out which rows can be re-registered.
 */
@Component
@RequiredArgsConstructor
public class RegistrationAssembler {

    private final ParticipantRepository participantRepository;
    private final CourseRepository courseRepository;
    private final ExamSessionRepository examSessionRepository;
    private final CertificateRepository certificateRepository;
    private final RegistrationRepository registrationRepository;

    @Transactional(readOnly = true)
    public List<RegistrationResponse> toResponses(List<Registration> registrations) {
        if (registrations.isEmpty()) {
            return List.of();
        }
        Map<Long, Participant> participants =
                participantRepository.findAllById(distinct(registrations, Registration::getParticipantId)).stream()
                        .collect(Collectors.toMap(Participant::getId, Function.identity()));
        Map<Long, Course> courses =
                courseRepository.findAllById(distinct(registrations, Registration::getCourseId)).stream()
                        .collect(Collectors.toMap(Course::getId, Function.identity()));
        Map<Long, ExamSession> sessions =
                examSessionRepository.findAllById(distinct(registrations, Registration::getExamSessionId)).stream()
                        .collect(Collectors.toMap(ExamSession::getId, Function.identity()));
        Map<Long, Certificate> certificates =
                certificateRepository.findByRegistrationIdIn(distinct(registrations, Registration::getId)).stream()
                        .collect(Collectors.toMap(Certificate::getRegistrationId, Function.identity()));
        Set<ParticipantCourse> openRegistrations = findOpenRegistrations(registrations);

        return registrations.stream()
                .map(registration -> RegistrationResponse.from(
                        registration,
                        participants.get(registration.getParticipantId()),
                        courses.get(registration.getCourseId()),
                        sessions.get(registration.getExamSessionId()),
                        certificates.get(registration.getId()),
                        isReregistrable(registration, openRegistrations)))
                .toList();
    }

    public RegistrationResponse toResponse(Registration registration) {
        return toResponses(List.of(registration)).getFirst();
    }

    // Participant and course pairs that already have an open registration, loaded only for failed or absent rows.
    private Set<ParticipantCourse> findOpenRegistrations(List<Registration> registrations) {
        List<Registration> reregistrable = registrations.stream()
                .filter(registration -> Registration.Status.REREGISTRABLE.contains(registration.getStatus()))
                .toList();
        if (reregistrable.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(registrationRepository.findParticipantCourses(
                distinct(reregistrable, Registration::getParticipantId), Registration.Status.OPEN));
    }

    private static boolean isReregistrable(Registration registration, Set<ParticipantCourse> openRegistrations) {
        return Registration.Status.REREGISTRABLE.contains(registration.getStatus())
                && !openRegistrations.contains(
                        new ParticipantCourse(registration.getParticipantId(), registration.getCourseId()));
    }

    private static List<Long> distinct(List<Registration> registrations, Function<Registration, Long> idGetter) {
        return registrations.stream()
                .map(idGetter)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
