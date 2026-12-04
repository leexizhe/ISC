package sg.isc.registration.session;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamSessionRepository extends JpaRepository<ExamSession, Long> {

    /** {@code openOnly} excludes sessions whose results are released. */
    @EntityGraph(attributePaths = "course")
    @Query("""
            select s from ExamSession s
            where (:status is null or s.status = :status)
              and (:courseId is null or s.course.id = :courseId)
              and (:openOnly = false
                   or s.status <> sg.isc.registration.session.ExamSession.Status.RESULTS_RELEASED)
            order by s.examDate desc, s.startTime desc
            """)
    List<ExamSession> search(
            @Param("status") ExamSession.Status status,
            @Param("courseId") Long courseId,
            @Param("openOnly") boolean openOnly);

    @EntityGraph(attributePaths = "course")
    @Query("select s from ExamSession s where s.id = :id")
    Optional<ExamSession> findWithCourse(@Param("id") Long id);

    @EntityGraph(attributePaths = "course")
    List<ExamSession> findTop8ByExamDateGreaterThanEqualAndStatusNotOrderByExamDateAscStartTimeAsc(
            LocalDate from, ExamSession.Status status);

    interface SessionCount {
        Long getSessionId();

        long getCount();
    }

    @Query("""
            select r.examSession.id as sessionId, count(r) as count from Registration r
            where r.examSession.id in :ids group by r.examSession.id
            """)
    List<SessionCount> countRegistrations(@Param("ids") Collection<Long> sessionIds);

    /** Number of registrations in each of the given sessions; sessions with none are absent from the map. */
    default Map<Long, Long> registrationCounts(Collection<Long> sessionIds) {
        if (sessionIds.isEmpty()) {
            return Map.of();
        }
        return countRegistrations(sessionIds).stream()
                .collect(Collectors.toMap(SessionCount::getSessionId, SessionCount::getCount));
    }
}
