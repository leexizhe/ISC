package sg.isc.registration.registration;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    boolean existsByParticipantIdAndCourseIdAndStatusIn(
            Long participantId, Long courseId, Collection<Registration.Status> statuses);

    @Query("select coalesce(max(r.attemptNo), 0) from Registration r where r.participant.id = :pid and r.course.id = :cid")
    int maxAttemptNo(@Param("pid") Long participantId, @Param("cid") Long courseId);

    @EntityGraph(attributePaths = {"participant", "course", "examSession"})
    @Query("select r from Registration r where r.id = :id")
    Optional<Registration> findWithDetails(@Param("id") Long id);

    @EntityGraph(attributePaths = {"participant", "course", "examSession"})
    @Query("""
            select r from Registration r
            where (:status is null or r.status = :status)
              and (:courseId is null or r.course.id = :courseId)
            order by r.registeredAt
            """)
    List<Registration> search(@Param("status") Registration.Status status, @Param("courseId") Long courseId);

    @EntityGraph(attributePaths = {"participant", "course"})
    List<Registration> findByExamSessionIdOrderByParticipantFullName(Long sessionId);

    long countByExamSessionId(Long sessionId);

    @EntityGraph(attributePaths = {"course", "examSession"})
    List<Registration> findByParticipantIdOrderByRegisteredAtDesc(Long participantId);

    @EntityGraph(attributePaths = {"participant", "course"})
    List<Registration> findByIdIn(Collection<Long> ids);

    interface StatusCount {
        Registration.Status getStatus();

        long getCount();
    }

    @Query("select r.status as status, count(r) as count from Registration r group by r.status")
    List<StatusCount> countGroupedByStatus();

    default Map<Registration.Status, Long> countByStatus() {
        return countGroupedByStatus().stream()
                .collect(Collectors.toMap(StatusCount::getStatus, StatusCount::getCount));
    }

    interface PendingCount {
        Long getCourseId();

        long getCount();
    }

    @Query("""
            select r.course.id as courseId, count(r) as count from Registration r
            where r.status = sg.isc.registration.registration.Registration.Status.PENDING
            group by r.course.id
            """)
    List<PendingCount> countPendingByCourse();
}
