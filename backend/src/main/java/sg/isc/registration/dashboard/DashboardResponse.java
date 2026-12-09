package sg.isc.registration.dashboard;

import java.util.List;
import sg.isc.registration.session.ExamSessionResponse;

public record DashboardResponse(
        long pending,
        long scheduled,
        long passed,
        long failed,
        long failedEmails,
        List<PendingByCourse> pendingByCourse,
        List<ExamSessionResponse> upcomingSessions) {

    public record PendingByCourse(Long courseId, String courseCode, String courseName, long count) {}
}
