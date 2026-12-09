package sg.isc.registration.registration;

import static sg.isc.registration.common.ErrorCode.COURSE_INACTIVE;
import static sg.isc.registration.common.ErrorCode.DUPLICATE_OPEN_REGISTRATION;
import static sg.isc.registration.common.ErrorCode.REGISTRATION_NOT_CANCELLABLE;
import static sg.isc.registration.common.ErrorCode.REGISTRATION_NOT_FOUND;
import static sg.isc.registration.common.ErrorCode.REGISTRATION_NOT_REREGISTRABLE;
import static sg.isc.registration.registration.Registration.Status.ABSENT;
import static sg.isc.registration.registration.Registration.Status.CANCELLED;
import static sg.isc.registration.registration.Registration.Status.FAILED;
import static sg.isc.registration.registration.Registration.Status.PENDING;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sg.isc.registration.course.Course;
import sg.isc.registration.course.CourseService;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.participant.ParticipantService;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private static final String REGISTRATIONS_CREATED_METRIC = "isc.registrations.created";
    private static final int INITIAL_VERSION = 0;

    private final RegistrationRepository registrationRepository;
    private final RegistrationAssembler registrationAssembler;
    private final ParticipantService participantService;
    private final CourseService courseService;
    private final MeterRegistry meterRegistry;

    @Transactional
    public RegistrationResponse register(RegistrationCreateRequest request) {
        Course course = courseService.getCourse(request.courseId());
        validateCourseActive(course);
        Participant participant = participantService.upsert(request.participant());
        return registrationAssembler.toResponse(createPending(participant.getId(), course, request.remarks()));
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> list(Registration.Status status, Long courseId) {
        return registrationAssembler.toResponses(registrationRepository.search(status, courseId));
    }

    @Transactional
    public RegistrationResponse cancel(Long registrationId) {
        int updatedRows = registrationRepository.transitionStatus(registrationId, PENDING, CANCELLED);
        Registration registration = getRegistration(registrationId);
        if (updatedRows != 1) {
            log.warn("Cancel rejected registrationId={} status={}", registrationId, registration.getStatus());
            throw new RegistrationException(
                    "Only pending registrations can be cancelled; this one is " + registration.getStatus(),
                    REGISTRATION_NOT_CANCELLABLE);
        }
        log.info("Registration cancelled registrationId={}", registrationId);
        return registrationAssembler.toResponse(registration);
    }

    /** Creates the next attempt for a participant who failed or was absent. */
    @Transactional
    public RegistrationResponse reregister(Long registrationId) {
        Registration previous = getRegistration(registrationId);
        validateReregistrable(previous);
        Course course = courseService.getCourse(previous.getCourseId());
        validateCourseActive(course);
        String remarks = "Re-registration after attempt " + previous.getAttemptNo();
        return registrationAssembler.toResponse(createPending(previous.getParticipantId(), course, remarks));
    }

    private Registration createPending(Long participantId, Course course, String remarks) {
        validateNoOpenRegistration(participantId, course);
        Registration registration = buildPendingRegistration(participantId, course, remarks);
        // Flush now so a concurrent duplicate trips the open-registration unique index here, not at commit.
        Registration saved;
        try {
            saved = registrationRepository.saveAndFlush(registration);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Concurrent open registration participantId={} courseId={}", participantId, course.getId());
            throw new RegistrationException(
                    "This participant already has an open registration for " + course.getCode(),
                    DUPLICATE_OPEN_REGISTRATION);
        }
        meterRegistry
                .counter(REGISTRATIONS_CREATED_METRIC, "course", course.getCode())
                .increment();
        log.info(
                "Registration created registrationId={} participantId={} courseId={} attemptNo={}",
                saved.getId(),
                participantId,
                course.getId(),
                saved.getAttemptNo());
        return saved;
    }

    private Registration getRegistration(Long registrationId) {
        return registrationRepository
                .findById(registrationId)
                .orElseThrow(() ->
                        new RegistrationException("Registration not found: " + registrationId, REGISTRATION_NOT_FOUND));
    }

    private void validateCourseActive(Course course) {
        if (Boolean.TRUE.equals(course.getActive())) {
            return;
        }
        log.warn("Registration rejected, course inactive courseId={}", course.getId());
        throw new RegistrationException(
                "Course " + course.getCode() + " is not open for registration", COURSE_INACTIVE);
    }

    private void validateNoOpenRegistration(Long participantId, Course course) {
        if (!registrationRepository.existsByParticipantIdAndCourseIdAndStatusIn(
                participantId, course.getId(), Registration.Status.OPEN)) {
            return;
        }
        log.warn("Duplicate open registration participantId={} courseId={}", participantId, course.getId());
        throw new RegistrationException(
                "This participant already has an open registration for " + course.getCode()
                        + ". Check the pending list or exam sessions.",
                DUPLICATE_OPEN_REGISTRATION);
    }

    private void validateReregistrable(Registration previous) {
        if (isReregistrable(previous)) {
            return;
        }
        log.warn("Re-register rejected registrationId={} status={}", previous.getId(), previous.getStatus());
        throw new RegistrationException(
                "Only failed or absent registrations can be re-registered", REGISTRATION_NOT_REREGISTRABLE);
    }

    private boolean isReregistrable(Registration registration) {
        return registration.getStatus() == FAILED || registration.getStatus() == ABSENT;
    }

    private Registration buildPendingRegistration(Long participantId, Course course, String remarks) {
        Registration registration = new Registration();
        registration.setParticipantId(participantId);
        registration.setCourseId(course.getId());
        registration.setStatus(PENDING);
        registration.setAttemptNo(registrationRepository.findMaxAttemptNo(participantId, course.getId()) + 1);
        registration.setRemarks(StringUtils.hasText(remarks) ? remarks.trim() : null);
        registration.setVersion(INITIAL_VERSION);
        return registration;
    }
}
