package sg.isc.registration.registration;

import java.util.List;
import java.util.Map;
import java.util.Objects;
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
import sg.isc.registration.session.ExamSession;
import sg.isc.registration.session.ExamSessionRepository;

/** Builds registration responses, batch-loading participants, courses, sessions and certificates by id. */
@Component
@RequiredArgsConstructor
public class RegistrationAssembler {

    private final ParticipantRepository participantRepository;
    private final CourseRepository courseRepository;
    private final ExamSessionRepository examSessionRepository;
    private final CertificateRepository certificateRepository;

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

        return registrations.stream()
                .map(registration -> RegistrationResponse.from(
                        registration,
                        participants.get(registration.getParticipantId()),
                        courses.get(registration.getCourseId()),
                        sessions.get(registration.getExamSessionId()),
                        certificates.get(registration.getId())))
                .toList();
    }

    public RegistrationResponse toResponse(Registration registration) {
        return toResponses(List.of(registration)).getFirst();
    }

    private static List<Long> distinct(List<Registration> registrations, Function<Registration, Long> idGetter) {
        return registrations.stream()
                .map(idGetter)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
