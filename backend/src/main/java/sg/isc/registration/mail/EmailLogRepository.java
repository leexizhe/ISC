package sg.isc.registration.mail;

import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/** Status changes are conditional UPDATEs, each in its own short transaction: SMTP is never inside one. */
public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    @Query("""
            SELECT e FROM EmailLog e
            WHERE (:status IS NULL OR e.status = :status)
              AND (:examSessionId IS NULL OR e.examSessionId = :examSessionId)
            """)
    Page<EmailLog> search(
            @Param("status") EmailLog.Status status, @Param("examSessionId") Long examSessionId, Pageable pageable);

    long countByStatus(EmailLog.Status status);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE EmailLog e
            SET e.status = :sent, e.subject = :subject, e.errorMessage = NULL, e.sentAt = :sentAt,
                e.attempts = e.attempts + 1
            WHERE e.id = :id AND e.status = :pending
            """)
    int markSent(
            @Param("id") Long id,
            @Param("subject") String subject,
            @Param("sentAt") Instant sentAt,
            @Param("pending") EmailLog.Status pending,
            @Param("sent") EmailLog.Status sent);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE EmailLog e
            SET e.status = :failed, e.subject = :subject, e.errorMessage = :errorMessage, e.attempts = e.attempts + 1
            WHERE e.id = :id AND e.status = :pending
            """)
    int markFailed(
            @Param("id") Long id,
            @Param("subject") String subject,
            @Param("errorMessage") String errorMessage,
            @Param("pending") EmailLog.Status pending,
            @Param("failed") EmailLog.Status failed);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE EmailLog e SET e.status = :failed, e.errorMessage = :errorMessage
            WHERE e.status = :pending
            """)
    int markInterrupted(
            @Param("errorMessage") String errorMessage,
            @Param("pending") EmailLog.Status pending,
            @Param("failed") EmailLog.Status failed);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE EmailLog e SET e.status = :pending, e.recipient = :recipient
            WHERE e.id = :id AND e.status <> :pending
            """)
    int markPendingForResend(
            @Param("id") Long id, @Param("recipient") String recipient, @Param("pending") EmailLog.Status pending);
}
