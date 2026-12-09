package sg.isc.registration.session;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import sg.isc.registration.course.Course;

public record ExamSessionResponse(
        Long id,
        Long courseId,
        String courseCode,
        String courseName,
        LocalDate examDate,
        LocalTime startTime,
        String venue,
        String coordinatorName,
        String coordinatorEmail,
        Integer capacity,
        Long participantCount,
        ExamSession.Status status,
        Instant notifiedAt,
        Instant resultsReleasedAt) {

    public static ExamSessionResponse from(ExamSession session, Course course, long participantCount) {
        return new ExamSessionResponse(
                session.getId(),
                course.getId(),
                course.getCode(),
                course.getName(),
                session.getExamDate(),
                session.getStartTime(),
                session.getVenue(),
                session.getCoordinatorName(),
                session.getCoordinatorEmail(),
                session.getCapacity(),
                participantCount,
                session.getStatus(),
                session.getNotifiedAt(),
                session.getResultsReleasedAt());
    }
}
