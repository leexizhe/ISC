package sg.isc.registration.session;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sg.isc.registration.certificate.CertificateService;
import sg.isc.registration.common.BusinessException;
import sg.isc.registration.course.CourseRepository;
import sg.isc.registration.mail.MailEvents;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.registration.RegistrationMapper;
import sg.isc.registration.registration.RegistrationRepository;
import sg.isc.registration.session.ExamSessionDtos.CreateSessionRequest;
import sg.isc.registration.session.ExamSessionDtos.ResultEntry;
import sg.isc.registration.session.ExamSessionDtos.SessionDetail;
import sg.isc.registration.session.ExamSessionDtos.SessionDto;
import sg.isc.registration.session.ExamSessionDtos.SessionFields;

@Service
public class ExamSessionService {

    private final ExamSessionRepository sessions;
    private final RegistrationRepository registrations;
    private final CourseRepository courses;
    private final CertificateService certificateService;
    private final RegistrationMapper mapper;
    private final ApplicationEventPublisher events;

    public ExamSessionService(
            ExamSessionRepository sessions,
            RegistrationRepository registrations,
            CourseRepository courses,
            CertificateService certificateService,
            RegistrationMapper mapper,
            ApplicationEventPublisher events) {
        this.sessions = sessions;
        this.registrations = registrations;
        this.courses = courses;
        this.certificateService = certificateService;
        this.mapper = mapper;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<SessionDto> list(ExamSession.Status status, Long courseId, boolean openOnly) {
        return toDtos(sessions.search(status, courseId, openOnly));
    }

    /** Maps sessions to DTOs with their participant counts, counting only these sessions. Call inside a transaction. */
    public List<SessionDto> toDtos(List<ExamSession> list) {
        Map<Long, Long> counts = sessions.registrationCounts(list.stream().map(ExamSession::getId).toList());
        return list.stream()
                .map(s -> SessionDto.from(s, counts.getOrDefault(s.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public SessionDetail detail(Long id) {
        return detail(getWithCourse(id));
    }

    private SessionDetail detail(ExamSession s) {
        return detail(s, roster(s.getId()));
    }

    private SessionDetail detail(ExamSession s, List<Registration> regs) {
        return new SessionDetail(SessionDto.from(s, regs.size()), mapper.toDtos(regs));
    }

    /** Groups pending candidates of one course into a new exam session. */
    @Transactional
    public SessionDetail create(CreateSessionRequest req) {
        SessionFields f = req.session();
        if (f.examDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Exam date cannot be in the past");
        }
        ExamSession s = new ExamSession();
        s.setCourse(courses.getOrThrow(req.courseId()));
        apply(s, f);
        sessions.save(s);
        assign(s, req.registrationIds(), 0);
        return detail(s);
    }

    @Transactional
    public SessionDetail update(Long id, SessionFields f) {
        ExamSession s = getWithCourse(id);
        requireNotReleased(s);
        long current = registrations.countByExamSessionId(id);
        if (f.capacity() < current) {
            throw new BusinessException("Capacity cannot be lower than the " + current + " participants already in it");
        }
        apply(s, f);
        return detail(s);
    }

    @Transactional
    public SessionDetail addRegistrations(Long id, List<Long> registrationIds) {
        ExamSession s = getWithCourse(id);
        requireNotReleased(s);
        assign(s, registrationIds, registrations.countByExamSessionId(id));
        return detail(s);
    }

    @Transactional
    public SessionDetail removeRegistration(Long id, Long registrationId) {
        ExamSession s = getWithCourse(id);
        requireNotReleased(s);
        Registration r = registrations.findById(registrationId)
                .filter(reg -> reg.getExamSession() != null && reg.getExamSession().getId().equals(id))
                .orElseThrow(() -> BusinessException.notFound("Registration in this session", registrationId));
        r.setExamSession(null);
        r.setStatus(Registration.Status.PENDING);
        r.setResult(null);
        r.setAssessorRemarks(null);
        r.setResultRecordedAt(null);
        return detail(s);
    }

    /** Emails every participant their exam details and the coordinator the roster. */
    @Transactional
    public SessionDetail notifyParticipants(Long id) {
        ExamSession s = getWithCourse(id);
        requireNotReleased(s);
        List<Registration> regs = roster(id);
        if (regs.isEmpty()) {
            throw new BusinessException("Add participants before sending notifications");
        }
        s.setStatus(ExamSession.Status.NOTIFIED);
        s.setNotifiedAt(LocalDateTime.now());
        events.publishEvent(new MailEvents.SessionNotificationRequested(id));
        return detail(s, regs);
    }

    @Transactional
    public SessionDetail recordResults(Long id, List<ResultEntry> entries) {
        ExamSession s = getWithCourse(id);
        requireNotReleased(s);
        List<Registration> regs = roster(id);
        Map<Long, Registration> byId = regs.stream().collect(Collectors.toMap(Registration::getId, Function.identity()));
        for (ResultEntry e : entries) {
            Registration r = byId.get(e.registrationId());
            if (r == null) {
                throw BusinessException.notFound("Registration in this session", e.registrationId());
            }
            r.setResult(e.result());
            r.setAssessorRemarks(StringUtils.hasText(e.remarks()) ? e.remarks().trim() : null);
            r.setResultRecordedAt(e.result() == null ? null : LocalDateTime.now());
        }
        return detail(s, regs);
    }

    /** Finalises results: PASS issues an e-cert, FAIL/ABSENT invites the candidate to re-register. */
    @Transactional
    public SessionDetail release(Long id) {
        ExamSession s = getWithCourse(id);
        requireNotReleased(s);
        if (s.getExamDate().isAfter(LocalDate.now())) {
            throw new BusinessException("Results can only be released on or after the exam date ("
                    + s.getExamDate() + ")");
        }
        List<Registration> regs = roster(id);
        if (regs.isEmpty()) {
            throw new BusinessException("This session has no participants");
        }
        List<String> missing = regs.stream()
                .filter(r -> r.getResult() == null)
                .map(r -> r.getParticipant().getFullName())
                .toList();
        if (!missing.isEmpty()) {
            throw new BusinessException("Enter a result for every participant first. Missing: "
                    + String.join(", ", missing));
        }
        for (Registration r : regs) {
            r.setStatus(switch (r.getResult()) {
                case PASS -> Registration.Status.PASSED;
                case FAIL -> Registration.Status.FAILED;
                case ABSENT -> Registration.Status.ABSENT;
            });
        }
        certificateService.issueAll(
                regs.stream().filter(r -> r.getStatus() == Registration.Status.PASSED).toList(), LocalDate.now());
        s.setStatus(ExamSession.Status.RESULTS_RELEASED);
        s.setResultsReleasedAt(LocalDateTime.now());
        events.publishEvent(new MailEvents.ResultsReleased(id));
        return detail(s, regs);
    }

    private void assign(ExamSession s, List<Long> registrationIds, long alreadyInSession) {
        var ids = new HashSet<>(registrationIds);
        List<Registration> regs = registrations.findByIdIn(ids);
        if (regs.size() != ids.size()) {
            throw new BusinessException("Some selected registrations no longer exist. Please refresh.");
        }
        for (Registration r : regs) {
            if (r.getStatus() != Registration.Status.PENDING) {
                throw BusinessException.conflict(r.getParticipant().getFullName() + " is no longer pending ("
                        + r.getStatus() + ")");
            }
            if (!r.getCourse().getId().equals(s.getCourse().getId())) {
                throw new BusinessException(r.getParticipant().getFullName() + " is registered for "
                        + r.getCourse().getCode() + ", not " + s.getCourse().getCode());
            }
        }
        if (alreadyInSession + regs.size() > s.getCapacity()) {
            throw new BusinessException("Session capacity is " + s.getCapacity() + " but "
                    + (alreadyInSession + regs.size()) + " participants were selected");
        }
        for (Registration r : regs) {
            r.setExamSession(s);
            r.setStatus(Registration.Status.SCHEDULED);
        }
    }

    private List<Registration> roster(Long sessionId) {
        return registrations.findByExamSessionIdOrderByParticipantFullName(sessionId);
    }

    private static void apply(ExamSession s, SessionFields f) {
        s.setExamDate(f.examDate());
        s.setStartTime(f.startTime());
        s.setVenue(f.venue().trim());
        s.setCoordinatorName(f.coordinatorName().trim());
        s.setCoordinatorEmail(f.coordinatorEmail().trim().toLowerCase());
        s.setCapacity(f.capacity());
    }

    private static void requireNotReleased(ExamSession s) {
        if (s.getStatus() == ExamSession.Status.RESULTS_RELEASED) {
            throw new BusinessException("Results for this session have been released; it can no longer be changed");
        }
    }

    private ExamSession getWithCourse(Long id) {
        return sessions.findWithCourse(id).orElseThrow(() -> BusinessException.notFound("Exam session", id));
    }
}
