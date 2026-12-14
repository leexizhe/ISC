package sg.isc.registration.mail;

import static sg.isc.registration.common.ErrorCode.EXAM_SESSION_NOT_FOUND;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sg.isc.registration.certificate.Certificate;
import sg.isc.registration.certificate.CertificateRepository;
import sg.isc.registration.course.CourseService;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.participant.ParticipantPhoto;
import sg.isc.registration.participant.ParticipantPhotoRepository;
import sg.isc.registration.participant.ParticipantRepository;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.registration.RegistrationRepository;
import sg.isc.registration.session.ExamSession;
import sg.isc.registration.session.ExamSessionRepository;

@Component
@RequiredArgsConstructor
public class SessionMailDataLoader {

    private final ExamSessionRepository examSessionRepository;
    private final RegistrationRepository registrationRepository;
    private final ParticipantRepository participantRepository;
    private final CertificateRepository certificateRepository;
    private final ParticipantPhotoRepository participantPhotoRepository;
    private final CourseService courseService;

    @Transactional(readOnly = true)
    public SessionMailData load(Long examSessionId) {
        ExamSession examSession = examSessionRepository
                .findById(examSessionId)
                .orElseThrow(
                        () -> new EmailException("Exam session not found: " + examSessionId, EXAM_SESSION_NOT_FOUND));
        List<Registration> registrations = registrationRepository.findRoster(examSessionId);
        Map<Long, Participant> participants =
                participantRepository
                        .findAllById(registrations.stream()
                                .map(Registration::getParticipantId)
                                .toList())
                        .stream()
                        .collect(Collectors.toMap(Participant::getId, Function.identity()));
        Map<Long, Certificate> certificates =
                certificateRepository
                        .findByRegistrationIdIn(
                                registrations.stream().map(Registration::getId).toList())
                        .stream()
                        .collect(Collectors.toMap(Certificate::getRegistrationId, Function.identity()));
        Map<Long, byte[]> photos = participantPhotoRepository
                .findAllById(registrations.stream()
                        .filter(registration -> certificates.containsKey(registration.getId()))
                        .map(Registration::getParticipantId)
                        .toList())
                .stream()
                .collect(Collectors.toMap(ParticipantPhoto::getParticipantId, ParticipantPhoto::getContent));
        List<SessionMailData.RosterEntry> roster = registrations.stream()
                .map(registration -> new SessionMailData.RosterEntry(
                        registration, participants.get(registration.getParticipantId())))
                .toList();
        return new SessionMailData(
                examSession, courseService.getCourse(examSession.getCourseId()), roster, certificates, photos);
    }
}
