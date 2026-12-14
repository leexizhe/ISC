package sg.isc.registration.session;

import static sg.isc.registration.common.ErrorCode.COURSE_MISMATCH;
import static sg.isc.registration.common.ErrorCode.EXAM_DATE_IN_PAST;
import static sg.isc.registration.common.ErrorCode.EXAM_SESSION_NOT_FOUND;
import static sg.isc.registration.common.ErrorCode.REGISTRATION_NOT_IN_SESSION;
import static sg.isc.registration.common.ErrorCode.REGISTRATION_STATE_CHANGED;
import static sg.isc.registration.common.ErrorCode.RELEASE_BEFORE_EXAM_DATE;
import static sg.isc.registration.common.ErrorCode.RESULTS_INCOMPLETE;
import static sg.isc.registration.common.ErrorCode.SESSION_ALREADY_RELEASED;
import static sg.isc.registration.common.ErrorCode.SESSION_CAPACITY_EXCEEDED;
import static sg.isc.registration.common.ErrorCode.SESSION_EMPTY;
import static sg.isc.registration.registration.Registration.Status.PASSED;
import static sg.isc.registration.registration.Registration.Status.PENDING;
import static sg.isc.registration.registration.Registration.Status.SCHEDULED;
import static sg.isc.registration.session.ExamSession.Status.NOTIFIED;
import static sg.isc.registration.session.ExamSession.Status.PLANNED;
import static sg.isc.registration.session.ExamSession.Status.RESULTS_RELEASED;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import sg.isc.registration.certificate.CertificateService;
import sg.isc.registration.common.ConcurrentUpdateException;
import sg.isc.registration.common.PageQuery;
import sg.isc.registration.common.PageResponse;
import sg.isc.registration.course.Course;
import sg.isc.registration.course.CourseService;
import sg.isc.registration.mail.MailEvents;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.registration.RegistrationAssembler;
import sg.isc.registration.registration.RegistrationRepository;
import sg.isc.registration.session.ExamSessionResultsRequest.ResultEntry;

/**
 * Groups pending candidates into exam sessions and drives them to release. Every change claims the session row with a
 * conditional version bump; a concurrent change makes the claim match no row, and the whole transaction is retried.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExamSessionService {

    private static final long LOCK_RETRY_COUNT = 3;
    private static final long LOCK_RETRY_DELAY_MS = 100;
    private static final double LOCK_RETRY_MULTIPLIER = 2;
    private static final long LOCK_RETRY_MAX_DELAY_MS = 400;
    private static final long LOCK_RETRY_JITTER_MS = 50;
    private static final int INITIAL_VERSION = 0;
    private static final long NO_EXISTING_PARTICIPANTS = 0;
    private static final String RESULTS_RELEASED_METRIC = "isc.results.released";
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "examDate", "startTime");

    private final ExamSessionRepository examSessionRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationAssembler registrationAssembler;
    private final CourseService courseService;
    private final CertificateService certificateService;
    private final ApplicationEventPublisher eventPublisher;
    private final MeterRegistry meterRegistry;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<ExamSessionResponse> list(
            ExamSession.Status status, Long courseId, boolean openOnly, PageQuery pageQuery) {
        return PageResponse.from(
                examSessionRepository.search(
                        status, courseId, openOnly, RESULTS_RELEASED, pageQuery.toPageable(NEWEST_FIRST)),
                this::toResponses);
    }

    /** Sessions that are not released yet, from today onwards. */
    @Transactional(readOnly = true)
    public List<ExamSessionResponse> upcoming() {
        return toResponses(
                examSessionRepository.findTop8ByExamDateGreaterThanEqualAndStatusNotOrderByExamDateAscStartTimeAsc(
                        LocalDate.now(clock), RESULTS_RELEASED));
    }

    @Transactional(readOnly = true)
    public ExamSessionDetailResponse detail(Long examSessionId) {
        return buildDetail(getExamSession(examSessionId));
    }

    @Transactional
    public ExamSessionDetailResponse create(ExamSessionCreateRequest request) {
        ExamSessionFieldsRequest fields = request.session();
        validateExamDateNotPast(fields.examDate());
        Course course = courseService.getCourse(request.courseId());

        ExamSession session = examSessionRepository.saveAndFlush(buildExamSession(course.getId(), fields));
        scheduleRegistrations(session, course, request.registrationIds(), NO_EXISTING_PARTICIPANTS);
        log.info(
                "Exam session created examSessionId={} courseId={} examDate={} participants={}",
                session.getId(),
                course.getId(),
                session.getExamDate(),
                request.registrationIds().size());
        return buildDetail(getExamSession(session.getId()));
    }

    @Transactional
    @Retryable(
            includes = ConcurrentUpdateException.class,
            maxRetries = LOCK_RETRY_COUNT,
            delay = LOCK_RETRY_DELAY_MS,
            multiplier = LOCK_RETRY_MULTIPLIER,
            maxDelay = LOCK_RETRY_MAX_DELAY_MS,
            jitter = LOCK_RETRY_JITTER_MS)
    public ExamSessionDetailResponse update(Long examSessionId, ExamSessionFieldsRequest fields) {
        ExamSession session = getExamSession(examSessionId);
        validateNotReleased(session);
        if (!fields.examDate().equals(session.getExamDate())) {
            validateExamDateNotPast(fields.examDate());
        }
        long participantCount = registrationRepository.countByExamSessionId(examSessionId);
        validateCapacity(session, fields.capacity(), participantCount);

        int updatedRows = examSessionRepository.updateFields(
                examSessionId,
                session.getVersion(),
                RESULTS_RELEASED,
                fields.examDate(),
                fields.startTime(),
                fields.venue().trim(),
                fields.coordinatorName().trim(),
                fields.coordinatorEmail().trim().toLowerCase(Locale.ROOT),
                fields.capacity());
        validateClaimed(updatedRows, examSessionId);
        log.info("Exam session updated examSessionId={}", examSessionId);
        return buildDetail(getExamSession(examSessionId));
    }

    @Transactional
    @Retryable(
            includes = ConcurrentUpdateException.class,
            maxRetries = LOCK_RETRY_COUNT,
            delay = LOCK_RETRY_DELAY_MS,
            multiplier = LOCK_RETRY_MULTIPLIER,
            maxDelay = LOCK_RETRY_MAX_DELAY_MS,
            jitter = LOCK_RETRY_JITTER_MS)
    public ExamSessionDetailResponse addRegistrations(Long examSessionId, List<Long> registrationIds) {
        ExamSession session = getExamSession(examSessionId);
        validateNotReleased(session);
        claimSession(session);
        long alreadyInSession = registrationRepository.countByExamSessionId(examSessionId);
        scheduleRegistrations(
                session, courseService.getCourse(session.getCourseId()), registrationIds, alreadyInSession);
        // Already notified: the newcomers get their notice and the coordinator the new roster, without re-emailing
        // everyone else. The claim above guarantees the status read here is still current.
        if (session.getStatus() == NOTIFIED) {
            eventPublisher.publishEvent(
                    new MailEvents.ParticipantsAddedAfterNotice(examSessionId, List.copyOf(registrationIds)));
        }
        log.info("Registrations added examSessionId={} registrationIds={}", examSessionId, registrationIds);
        return buildDetail(getExamSession(examSessionId));
    }

    @Transactional
    @Retryable(
            includes = ConcurrentUpdateException.class,
            maxRetries = LOCK_RETRY_COUNT,
            delay = LOCK_RETRY_DELAY_MS,
            multiplier = LOCK_RETRY_MULTIPLIER,
            maxDelay = LOCK_RETRY_MAX_DELAY_MS,
            jitter = LOCK_RETRY_JITTER_MS)
    public ExamSessionDetailResponse removeRegistration(Long examSessionId, Long registrationId) {
        ExamSession session = getExamSession(examSessionId);
        validateNotReleased(session);
        claimSession(session);
        int updatedRows =
                registrationRepository.unscheduleFromSession(registrationId, examSessionId, SCHEDULED, PENDING);
        if (updatedRows != 1) {
            log.warn("Remove rejected examSessionId={} registrationId={}", examSessionId, registrationId);
            throw new ExamSessionException(
                    "Registration " + registrationId + " is not in this session", REGISTRATION_NOT_IN_SESSION);
        }
        log.info("Registration removed examSessionId={} registrationId={}", examSessionId, registrationId);
        return buildDetail(getExamSession(examSessionId));
    }

    /** Emails every participant their exam details and the coordinator the roster, once the change commits. */
    @Transactional
    @Retryable(
            includes = ConcurrentUpdateException.class,
            maxRetries = LOCK_RETRY_COUNT,
            delay = LOCK_RETRY_DELAY_MS,
            multiplier = LOCK_RETRY_MULTIPLIER,
            maxDelay = LOCK_RETRY_MAX_DELAY_MS,
            jitter = LOCK_RETRY_JITTER_MS)
    public ExamSessionDetailResponse notifyParticipants(Long examSessionId) {
        ExamSession session = getExamSession(examSessionId);
        validateNotReleased(session);
        validateNotEmpty(examSessionId, registrationRepository.countByExamSessionId(examSessionId));

        int updatedRows = examSessionRepository.markNotified(
                examSessionId, session.getVersion(), RESULTS_RELEASED, NOTIFIED, clock.instant());
        validateClaimed(updatedRows, examSessionId);
        eventPublisher.publishEvent(new MailEvents.SessionNotificationRequested(examSessionId));
        log.info("Exam session notified examSessionId={}", examSessionId);
        return buildDetail(getExamSession(examSessionId));
    }

    @Transactional
    @Retryable(
            includes = ConcurrentUpdateException.class,
            maxRetries = LOCK_RETRY_COUNT,
            delay = LOCK_RETRY_DELAY_MS,
            multiplier = LOCK_RETRY_MULTIPLIER,
            maxDelay = LOCK_RETRY_MAX_DELAY_MS,
            jitter = LOCK_RETRY_JITTER_MS)
    public ExamSessionDetailResponse recordResults(Long examSessionId, List<ResultEntry> entries) {
        ExamSession session = getExamSession(examSessionId);
        validateNotReleased(session);
        claimSession(session);
        Instant now = clock.instant();
        for (ResultEntry entry : entries) {
            int updatedRows = registrationRepository.recordResult(
                    entry.registrationId(),
                    examSessionId,
                    entry.result(),
                    StringUtils.hasText(entry.remarks()) ? entry.remarks().trim() : null,
                    entry.result() == null ? null : now,
                    SCHEDULED);
            if (updatedRows != 1) {
                log.warn("Result rejected examSessionId={} registrationId={}", examSessionId, entry.registrationId());
                throw new ExamSessionException(
                        "Registration " + entry.registrationId() + " is not in this session",
                        REGISTRATION_NOT_IN_SESSION);
            }
        }
        log.info("Results recorded examSessionId={} entries={}", examSessionId, entries.size());
        return buildDetail(getExamSession(examSessionId));
    }

    /** Finalises results: PASS issues an e-cert, FAIL/ABSENT invites the candidate to re-register. */
    @Transactional
    @Retryable(
            includes = ConcurrentUpdateException.class,
            maxRetries = LOCK_RETRY_COUNT,
            delay = LOCK_RETRY_DELAY_MS,
            multiplier = LOCK_RETRY_MULTIPLIER,
            maxDelay = LOCK_RETRY_MAX_DELAY_MS,
            jitter = LOCK_RETRY_JITTER_MS)
    public ExamSessionDetailResponse release(Long examSessionId) {
        // Phase 1: validate the session and its roster
        ExamSession session = getExamSession(examSessionId);
        LocalDate today = LocalDate.now(clock);
        validateNotReleased(session);
        validateExamDateReached(session, today);
        List<Registration> roster = registrationRepository.findRoster(examSessionId);
        validateNotEmpty(examSessionId, roster.size());
        validateResultsComplete(examSessionId, roster);

        // Phase 2: claim the session by flipping it to RESULTS_RELEASED
        int updatedRows = examSessionRepository.markReleased(
                examSessionId, session.getVersion(), RESULTS_RELEASED, clock.instant());
        validateClaimed(updatedRows, examSessionId);

        // Phase 3: move every scheduled registration to its final status
        Map<Registration.Result, Long> resultCounts =
                roster.stream().collect(Collectors.groupingBy(Registration::getResult, Collectors.counting()));
        int finalised = 0;
        for (Registration.Result result : resultCounts.keySet()) {
            finalised +=
                    registrationRepository.finaliseResults(examSessionId, result, SCHEDULED, result.getFinalStatus());
        }
        if (finalised != roster.size()) {
            throw new ConcurrentUpdateException("Roster of exam session " + examSessionId + " changed during release");
        }

        // Phase 4: issue certificates; mail goes out after commit
        List<Long> passedIds = roster.stream()
                .filter(registration -> registration.getResult().getFinalStatus() == PASSED)
                .map(Registration::getId)
                .toList();
        certificateService.issueAll(courseService.getCourse(session.getCourseId()), passedIds, today);
        eventPublisher.publishEvent(new MailEvents.ResultsReleased(examSessionId));

        resultCounts.forEach((result, count) -> meterRegistry
                .counter(RESULTS_RELEASED_METRIC, "result", result.name())
                .increment(count));
        log.info("Results released examSessionId={} results={}", examSessionId, resultCounts);
        return buildDetail(getExamSession(examSessionId));
    }

    public List<ExamSessionResponse> toResponses(List<ExamSession> sessions) {
        if (sessions.isEmpty()) {
            return List.of();
        }
        List<Long> sessionIds = sessions.stream().map(ExamSession::getId).toList();
        Map<Long, Long> counts = registrationRepository.countBySessions(sessionIds).stream()
                .collect(Collectors.toMap(
                        RegistrationRepository.SessionCount::examSessionId,
                        RegistrationRepository.SessionCount::count));
        Map<Long, Course> courses = courseService.getCourses(
                sessions.stream().map(ExamSession::getCourseId).collect(Collectors.toSet()));
        return sessions.stream()
                .map(session -> ExamSessionResponse.from(
                        session, courses.get(session.getCourseId()), counts.getOrDefault(session.getId(), 0L)))
                .toList();
    }

    private void scheduleRegistrations(
            ExamSession session, Course course, Collection<Long> registrationIds, long alreadyInSession) {
        Set<Long> ids = new LinkedHashSet<>(registrationIds);
        List<Registration> registrations = registrationRepository.findAllById(ids);
        validateSchedulable(session, course, ids, registrations);
        validateCapacity(session, session.getCapacity(), alreadyInSession + ids.size());

        int updatedRows =
                registrationRepository.scheduleIntoSession(ids, session.getId(), course.getId(), PENDING, SCHEDULED);
        if (updatedRows != ids.size()) {
            log.warn(
                    "Scheduling raced examSessionId={} expected={} updated={}",
                    session.getId(),
                    ids.size(),
                    updatedRows);
            throw new ExamSessionException(
                    "Some selected registrations are no longer pending. Please refresh.", REGISTRATION_STATE_CHANGED);
        }
    }

    private void claimSession(ExamSession session) {
        validateClaimed(
                examSessionRepository.claim(session.getId(), session.getVersion(), RESULTS_RELEASED), session.getId());
    }

    private void validateClaimed(int updatedRows, Long examSessionId) {
        if (updatedRows != 1) {
            log.warn("Exam session claim lost examSessionId={}", examSessionId);
            throw new ConcurrentUpdateException("Exam session " + examSessionId + " was changed concurrently");
        }
    }

    private void validateSchedulable(
            ExamSession session, Course course, Set<Long> ids, List<Registration> registrations) {
        if (registrations.size() != ids.size()) {
            log.warn("Unknown registrations examSessionId={} requested={}", session.getId(), ids);
            throw new ExamSessionException(
                    "Some selected registrations no longer exist. Please refresh.", REGISTRATION_STATE_CHANGED);
        }
        for (Registration registration : registrations) {
            if (registration.getStatus() != PENDING) {
                log.warn(
                        "Registration not pending examSessionId={} registrationId={} status={}",
                        session.getId(),
                        registration.getId(),
                        registration.getStatus());
                throw new ExamSessionException(
                        "Registration " + registration.getId() + " is no longer pending (" + registration.getStatus()
                                + ")",
                        REGISTRATION_STATE_CHANGED);
            }
            if (!registration.getCourseId().equals(course.getId())) {
                log.warn(
                        "Course mismatch examSessionId={} registrationId={} courseId={}",
                        session.getId(),
                        registration.getId(),
                        registration.getCourseId());
                throw new ExamSessionException(
                        "Registration " + registration.getId() + " is for a different course than " + course.getCode(),
                        COURSE_MISMATCH);
            }
        }
    }

    private void validateCapacity(ExamSession session, int capacity, long participantCount) {
        if (participantCount <= capacity) {
            return;
        }
        log.warn(
                "Capacity exceeded examSessionId={} capacity={} participants={}",
                session.getId(),
                capacity,
                participantCount);
        throw new ExamSessionException(
                "Session capacity is " + capacity + " but it would have " + participantCount + " participants",
                SESSION_CAPACITY_EXCEEDED);
    }

    private void validateExamDateNotPast(LocalDate examDate) {
        if (!examDate.isBefore(LocalDate.now(clock))) {
            return;
        }
        log.warn("Exam date in the past examDate={}", examDate);
        throw new ExamSessionException("Exam date cannot be in the past", EXAM_DATE_IN_PAST);
    }

    private void validateNotReleased(ExamSession session) {
        if (session.getStatus() != RESULTS_RELEASED) {
            return;
        }
        log.warn("Change rejected, results released examSessionId={}", session.getId());
        throw new ExamSessionException(
                "Results for this session have been released; it can no longer be changed", SESSION_ALREADY_RELEASED);
    }

    private void validateNotEmpty(Long examSessionId, long participantCount) {
        if (participantCount > 0) {
            return;
        }
        log.warn("Exam session has no participants examSessionId={}", examSessionId);
        throw new ExamSessionException("This session has no participants", SESSION_EMPTY);
    }

    private void validateExamDateReached(ExamSession session, LocalDate today) {
        if (!session.getExamDate().isAfter(today)) {
            return;
        }
        log.warn("Release before exam date examSessionId={} examDate={}", session.getId(), session.getExamDate());
        throw new ExamSessionException(
                "Results can only be released on or after the exam date (" + session.getExamDate() + ")",
                RELEASE_BEFORE_EXAM_DATE);
    }

    private void validateResultsComplete(Long examSessionId, List<Registration> roster) {
        List<Long> missing = roster.stream()
                .filter(registration -> registration.getResult() == null)
                .map(Registration::getId)
                .toList();
        if (missing.isEmpty()) {
            return;
        }
        log.warn("Results incomplete examSessionId={} missingRegistrationIds={}", examSessionId, missing);
        throw new ExamSessionException(
                "Enter a result for every participant first (" + missing.size() + " missing)", RESULTS_INCOMPLETE);
    }

    private ExamSession getExamSession(Long examSessionId) {
        return examSessionRepository
                .findById(examSessionId)
                .orElseThrow(() ->
                        new ExamSessionException("Exam session not found: " + examSessionId, EXAM_SESSION_NOT_FOUND));
    }

    private ExamSessionDetailResponse buildDetail(ExamSession session) {
        List<Registration> roster = registrationRepository.findRoster(session.getId());
        Course course = courseService.getCourse(session.getCourseId());
        return new ExamSessionDetailResponse(
                ExamSessionResponse.from(session, course, roster.size()), registrationAssembler.toResponses(roster));
    }

    private static ExamSession buildExamSession(Long courseId, ExamSessionFieldsRequest fields) {
        ExamSession session = new ExamSession();
        session.setCourseId(courseId);
        session.setExamDate(fields.examDate());
        session.setStartTime(fields.startTime());
        session.setVenue(fields.venue().trim());
        session.setCoordinatorName(fields.coordinatorName().trim());
        session.setCoordinatorEmail(fields.coordinatorEmail().trim().toLowerCase(Locale.ROOT));
        session.setCapacity(fields.capacity());
        session.setStatus(PLANNED);
        session.setVersion(INITIAL_VERSION);
        return session;
    }
}
