package sg.isc.registration.mail;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    @Query("""
            select e from EmailLog e
            where (:status is null or e.status = :status)
              and (:sessionId is null or e.examSessionId = :sessionId)
            order by e.createdAt desc, e.id desc
            """)
    List<EmailLog> search(
            @Param("status") EmailLog.Status status, @Param("sessionId") Long sessionId, Pageable pageable);

    long countByStatus(EmailLog.Status status);
}
