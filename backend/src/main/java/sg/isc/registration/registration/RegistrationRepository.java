package sg.isc.registration.registration;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    record StatusCount(Registration.Status status, Long count) {}

    record CourseCount(Long courseId, Long count) {}

    record SessionCount(Long examSessionId, Long count) {}

    record ParticipantCourse(Long participantId, Long courseId) {}

    boolean existsByParticipantIdAndCourseIdAndStatusIn(
            Long participantId, Long courseId, Collection<Registration.Status> statuses);

    @Query("""
            SELECT DISTINCT new sg.isc.registration.registration.RegistrationRepository$ParticipantCourse(
                r.participantId, r.courseId)
            FROM Registration r
            WHERE r.participantId IN :participantIds AND r.status IN :statuses
            """)
    List<ParticipantCourse> findParticipantCourses(
            @Param("participantIds") Collection<Long> participantIds,
            @Param("statuses") Collection<Registration.Status> statuses);

    @Query("""
            SELECT COALESCE(MAX(r.attemptNo), 0) FROM Registration r
            WHERE r.participantId = :participantId AND r.courseId = :courseId
            """)
    int findMaxAttemptNo(@Param("participantId") Long participantId, @Param("courseId") Long courseId);

    @Query("""
            SELECT r FROM Registration r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:courseId IS NULL OR r.courseId = :courseId)
            ORDER BY r.registeredAt, r.id
            """)
    List<Registration> search(@Param("status") Registration.Status status, @Param("courseId") Long courseId);

    List<Registration> findByParticipantIdOrderByRegisteredAtDesc(Long participantId);

    @Query("""
            SELECT r FROM Registration r JOIN Participant p ON p.id = r.participantId
            WHERE r.examSessionId = :examSessionId
            ORDER BY p.fullName, r.id
            """)
    List<Registration> findRoster(@Param("examSessionId") Long examSessionId);

    long countByExamSessionId(Long examSessionId);

    @Query("""
            SELECT new sg.isc.registration.registration.RegistrationRepository$StatusCount(r.status, COUNT(r))
            FROM Registration r GROUP BY r.status
            """)
    List<StatusCount> countByStatus();

    @Query("""
            SELECT new sg.isc.registration.registration.RegistrationRepository$CourseCount(r.courseId, COUNT(r))
            FROM Registration r WHERE r.status = :status GROUP BY r.courseId
            """)
    List<CourseCount> countByCourseWithStatus(@Param("status") Registration.Status status);

    @Query("""
            SELECT new sg.isc.registration.registration.RegistrationRepository$SessionCount(r.examSessionId, COUNT(r))
            FROM Registration r WHERE r.examSessionId IN :examSessionIds GROUP BY r.examSessionId
            """)
    List<SessionCount> countBySessions(@Param("examSessionIds") Collection<Long> examSessionIds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Registration r SET r.status = :toStatus, r.version = r.version + 1
            WHERE r.id = :id AND r.status = :fromStatus
            """)
    int transitionStatus(
            @Param("id") Long id,
            @Param("fromStatus") Registration.Status fromStatus,
            @Param("toStatus") Registration.Status toStatus);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Registration r
            SET r.status = :scheduled, r.examSessionId = :examSessionId, r.version = r.version + 1
            WHERE r.id IN :ids AND r.courseId = :courseId AND r.status = :pending
            """)
    int scheduleIntoSession(
            @Param("ids") Collection<Long> ids,
            @Param("examSessionId") Long examSessionId,
            @Param("courseId") Long courseId,
            @Param("pending") Registration.Status pending,
            @Param("scheduled") Registration.Status scheduled);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Registration r
            SET r.status = :pending, r.examSessionId = NULL, r.result = NULL, r.assessorRemarks = NULL,
                r.resultRecordedAt = NULL, r.version = r.version + 1
            WHERE r.id = :id AND r.examSessionId = :examSessionId AND r.status = :scheduled
            """)
    int unscheduleFromSession(
            @Param("id") Long id,
            @Param("examSessionId") Long examSessionId,
            @Param("scheduled") Registration.Status scheduled,
            @Param("pending") Registration.Status pending);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Registration r
            SET r.result = :result, r.assessorRemarks = :assessorRemarks, r.resultRecordedAt = :recordedAt,
                r.version = r.version + 1
            WHERE r.id = :id AND r.examSessionId = :examSessionId AND r.status = :scheduled
            """)
    int recordResult(
            @Param("id") Long id,
            @Param("examSessionId") Long examSessionId,
            @Param("result") Registration.Result result,
            @Param("assessorRemarks") String assessorRemarks,
            @Param("recordedAt") Instant recordedAt,
            @Param("scheduled") Registration.Status scheduled);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Registration r SET r.status = :finalStatus, r.version = r.version + 1
            WHERE r.examSessionId = :examSessionId AND r.result = :result AND r.status = :scheduled
            """)
    int finaliseResults(
            @Param("examSessionId") Long examSessionId,
            @Param("result") Registration.Result result,
            @Param("scheduled") Registration.Status scheduled,
            @Param("finalStatus") Registration.Status finalStatus);
}
