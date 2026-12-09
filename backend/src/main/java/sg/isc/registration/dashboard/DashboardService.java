package sg.isc.registration.dashboard;

import static sg.isc.registration.registration.Registration.Status.ABSENT;
import static sg.isc.registration.registration.Registration.Status.FAILED;
import static sg.isc.registration.registration.Registration.Status.PASSED;
import static sg.isc.registration.registration.Registration.Status.PENDING;
import static sg.isc.registration.registration.Registration.Status.SCHEDULED;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sg.isc.registration.course.Course;
import sg.isc.registration.course.CourseService;
import sg.isc.registration.mail.EmailLog;
import sg.isc.registration.mail.EmailLogRepository;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.registration.RegistrationRepository;
import sg.isc.registration.session.ExamSessionService;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final Comparator<Course> CATALOGUE_ORDER =
            Comparator.comparing(Course::getCategory).thenComparing(Course::getCode);

    private final RegistrationRepository registrationRepository;
    private final EmailLogRepository emailLogRepository;
    private final CourseService courseService;
    private final ExamSessionService examSessionService;

    @Transactional(readOnly = true)
    public DashboardResponse get() {
        Map<Registration.Status, Long> byStatus = registrationRepository.countByStatus().stream()
                .collect(Collectors.toMap(
                        RegistrationRepository.StatusCount::status, RegistrationRepository.StatusCount::count));
        return new DashboardResponse(
                byStatus.getOrDefault(PENDING, 0L),
                byStatus.getOrDefault(SCHEDULED, 0L),
                byStatus.getOrDefault(PASSED, 0L),
                byStatus.getOrDefault(FAILED, 0L) + byStatus.getOrDefault(ABSENT, 0L),
                emailLogRepository.countByStatus(EmailLog.Status.FAILED),
                buildPendingByCourse(),
                examSessionService.upcoming());
    }

    private List<DashboardResponse.PendingByCourse> buildPendingByCourse() {
        Map<Long, Long> pending = registrationRepository.countByCourseWithStatus(PENDING).stream()
                .collect(Collectors.toMap(
                        RegistrationRepository.CourseCount::courseId, RegistrationRepository.CourseCount::count));
        return courseService.getCourses(pending.keySet()).values().stream()
                .sorted(CATALOGUE_ORDER)
                .map(course -> new DashboardResponse.PendingByCourse(
                        course.getId(), course.getCode(), course.getName(), pending.get(course.getId())))
                .toList();
    }
}
