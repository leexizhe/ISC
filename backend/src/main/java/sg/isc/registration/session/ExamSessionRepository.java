package sg.isc.registration.session;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamSessionRepository extends JpaRepository<ExamSession, Long> {

    // openOnly = true excludes sessions whose results are released.
    @Query("""
            SELECT s FROM ExamSession s
            WHERE (:status IS NULL OR s.status = :status)
              AND (:courseId IS NULL OR s.courseId = :courseId)
              AND (:openOnly = FALSE OR s.status <> :released)
            """)
    Page<ExamSession> search(
            @Param("status") ExamSession.Status status,
            @Param("courseId") Long courseId,
            @Param("openOnly") boolean openOnly,
            @Param("released") ExamSession.Status released,
            Pageable pageable);

    List<ExamSession> findTop8ByExamDateGreaterThanEqualAndStatusNotOrderByExamDateAscStartTimeAsc(
            LocalDate from, ExamSession.Status status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ExamSession s SET s.version = s.version + 1
            WHERE s.id = :id AND s.version = :version AND s.status <> :released
            """)
    int claim(@Param("id") Long id, @Param("version") Integer version, @Param("released") ExamSession.Status released);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ExamSession s
            SET s.examDate = :examDate, s.startTime = :startTime, s.venue = :venue,
                s.coordinatorName = :coordinatorName, s.coordinatorEmail = :coordinatorEmail,
                s.capacity = :capacity, s.version = s.version + 1
            WHERE s.id = :id AND s.version = :version AND s.status <> :released
            """)
    int updateFields(
            @Param("id") Long id,
            @Param("version") Integer version,
            @Param("released") ExamSession.Status released,
            @Param("examDate") LocalDate examDate,
            @Param("startTime") LocalTime startTime,
            @Param("venue") String venue,
            @Param("coordinatorName") String coordinatorName,
            @Param("coordinatorEmail") String coordinatorEmail,
            @Param("capacity") Integer capacity);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ExamSession s SET s.status = :toStatus, s.notifiedAt = :at, s.version = s.version + 1
            WHERE s.id = :id AND s.version = :version AND s.status <> :released
            """)
    int markNotified(
            @Param("id") Long id,
            @Param("version") Integer version,
            @Param("released") ExamSession.Status released,
            @Param("toStatus") ExamSession.Status toStatus,
            @Param("at") Instant at);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE ExamSession s SET s.status = :released, s.resultsReleasedAt = :at, s.version = s.version + 1
            WHERE s.id = :id AND s.version = :version AND s.status <> :released
            """)
    int markReleased(
            @Param("id") Long id,
            @Param("version") Integer version,
            @Param("released") ExamSession.Status released,
            @Param("at") Instant at);
}
