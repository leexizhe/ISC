package sg.isc.registration.registration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sg.isc.registration.common.BusinessException;
import sg.isc.registration.course.Course;
import sg.isc.registration.course.CourseRepository;
import sg.isc.registration.participant.Participant;
import sg.isc.registration.participant.ParticipantDtos.ParticipantInput;
import sg.isc.registration.participant.ParticipantService;

@Service
public class RegistrationService {

    private final RegistrationRepository registrations;
    private final CourseRepository courses;
    private final ParticipantService participantService;
    private final RegistrationMapper mapper;

    public RegistrationService(
            RegistrationRepository registrations,
            CourseRepository courses,
            ParticipantService participantService,
            RegistrationMapper mapper) {
        this.registrations = registrations;
        this.courses = courses;
        this.participantService = participantService;
        this.mapper = mapper;
    }

    public record RegisterRequest(
            @NotNull @Valid ParticipantInput participant, @NotNull Long courseId, @Size(max = 500) String remarks) {}

    @Transactional
    public RegistrationDto register(RegisterRequest req) {
        Course course = courses.getOrThrow(req.courseId());
        Participant participant = participantService.upsert(req.participant());
        return mapper.toDto(createPending(participant, course, req.remarks()));
    }

    private Registration createPending(Participant participant, Course course, String remarks) {
        if (!course.isActive()) {
            throw new BusinessException("Course " + course.getCode() + " is not open for registration");
        }
        if (registrations.existsByParticipantIdAndCourseIdAndStatusIn(
                participant.getId(), course.getId(), Registration.Status.OPEN)) {
            throw BusinessException.conflict(participant.getFullName() + " already has an open registration for "
                    + course.getCode() + ". Check the pending list or exam sessions.");
        }
        Registration r = new Registration();
        r.setParticipant(participant);
        r.setCourse(course);
        r.setRemarks(remarks == null || remarks.isBlank() ? null : remarks.trim());
        r.setAttemptNo(registrations.maxAttemptNo(participant.getId(), course.getId()) + 1);
        return registrations.save(r);
    }

    @Transactional(readOnly = true)
    public List<RegistrationDto> list(Registration.Status status, Long courseId) {
        return mapper.toDtos(registrations.search(status, courseId));
    }

    @Transactional
    public RegistrationDto cancel(Long id) {
        Registration r = get(id);
        if (r.getStatus() != Registration.Status.PENDING) {
            throw new BusinessException("Only pending registrations can be cancelled"
                    + (r.getStatus() == Registration.Status.SCHEDULED ? " — remove it from its exam session first" : ""));
        }
        r.setStatus(Registration.Status.CANCELLED);
        return mapper.toDto(r);
    }

    /** Creates the next attempt for a participant who failed or was absent. */
    @Transactional
    public RegistrationDto reregister(Long id) {
        Registration previous = get(id);
        if (previous.getStatus() != Registration.Status.FAILED && previous.getStatus() != Registration.Status.ABSENT) {
            throw new BusinessException("Only failed or absent registrations can be re-registered");
        }
        return mapper.toDto(createPending(
                previous.getParticipant(), previous.getCourse(), "Re-registration after attempt "
                        + previous.getAttemptNo()));
    }

    private Registration get(Long id) {
        return registrations.findWithDetails(id).orElseThrow(() -> BusinessException.notFound("Registration", id));
    }
}
