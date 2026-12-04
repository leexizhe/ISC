package sg.isc.registration.dashboard;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sg.isc.registration.course.CourseRepository;
import sg.isc.registration.mail.EmailLog;
import sg.isc.registration.mail.EmailLogRepository;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.registration.RegistrationRepository;
import sg.isc.registration.session.ExamSession;
import sg.isc.registration.session.ExamSessionDtos.SessionDto;
import sg.isc.registration.session.ExamSessionRepository;
import sg.isc.registration.session.ExamSessionService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final RegistrationRepository registrations;
    private final ExamSessionRepository sessions;
    private final ExamSessionService sessionService;
    private final CourseRepository courses;
    private final EmailLogRepository emailLogs;

    public DashboardController(
            RegistrationRepository registrations,
            ExamSessionRepository sessions,
            ExamSessionService sessionService,
            CourseRepository courses,
            EmailLogRepository emailLogs) {
        this.registrations = registrations;
        this.sessions = sessions;
        this.sessionService = sessionService;
        this.courses = courses;
        this.emailLogs = emailLogs;
    }

    public record PendingByCourse(Long courseId, String courseCode, String courseName, long count) {}

    public record Dashboard(
            long pending,
            long scheduled,
            long passed,
            long failed,
            long failedEmails,
            List<PendingByCourse> pendingByCourse,
            List<SessionDto> upcomingSessions) {}

    @GetMapping
    @Transactional(readOnly = true)
    public Dashboard get() {
        Map<Long, Long> pending = registrations.countPendingByCourse().stream()
                .collect(Collectors.toMap(
                        RegistrationRepository.PendingCount::getCourseId, RegistrationRepository.PendingCount::getCount));
        List<PendingByCourse> byCourse = courses.findAllByOrderByCategoryAscCodeAsc().stream()
                .filter(c -> pending.containsKey(c.getId()))
                .map(c -> new PendingByCourse(c.getId(), c.getCode(), c.getName(), pending.get(c.getId())))
                .toList();
        List<SessionDto> upcoming = sessionService.toDtos(
                sessions.findTop8ByExamDateGreaterThanEqualAndStatusNotOrderByExamDateAscStartTimeAsc(
                        LocalDate.now(), ExamSession.Status.RESULTS_RELEASED));
        Map<Registration.Status, Long> byStatus = registrations.countByStatus();
        return new Dashboard(
                byStatus.getOrDefault(Registration.Status.PENDING, 0L),
                byStatus.getOrDefault(Registration.Status.SCHEDULED, 0L),
                byStatus.getOrDefault(Registration.Status.PASSED, 0L),
                byStatus.getOrDefault(Registration.Status.FAILED, 0L)
                        + byStatus.getOrDefault(Registration.Status.ABSENT, 0L),
                emailLogs.countByStatus(EmailLog.Status.FAILED),
                byCourse,
                upcoming);
    }
}
