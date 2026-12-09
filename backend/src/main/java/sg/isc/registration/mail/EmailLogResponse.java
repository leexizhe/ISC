package sg.isc.registration.mail;

import java.time.Instant;

public record EmailLogResponse(
        Long id,
        EmailLog.Type type,
        String recipient,
        String subject,
        EmailLog.Status status,
        String errorMessage,
        Long examSessionId,
        Long registrationId,
        Integer attempts,
        Instant createdAt,
        Instant sentAt) {

    public static EmailLogResponse from(EmailLog emailLog) {
        return new EmailLogResponse(
                emailLog.getId(),
                emailLog.getType(),
                emailLog.getRecipient(),
                emailLog.getSubject(),
                emailLog.getStatus(),
                emailLog.getErrorMessage(),
                emailLog.getExamSessionId(),
                emailLog.getRegistrationId(),
                emailLog.getAttempts(),
                emailLog.getCreatedAt(),
                emailLog.getSentAt());
    }
}
