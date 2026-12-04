package sg.isc.registration.mail;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private final EmailLogRepository emailLogs;
    private final MailService mail;

    public EmailController(EmailLogRepository emailLogs, MailService mail) {
        this.emailLogs = emailLogs;
        this.mail = mail;
    }

    public record EmailLogDto(
            Long id,
            EmailLog.Type type,
            String recipient,
            String subject,
            EmailLog.Status status,
            String errorMessage,
            Long examSessionId,
            Long registrationId,
            int attempts,
            LocalDateTime createdAt,
            LocalDateTime sentAt) {

        static EmailLogDto from(EmailLog e) {
            return new EmailLogDto(
                    e.getId(),
                    e.getType(),
                    e.getRecipient(),
                    e.getSubject(),
                    e.getStatus(),
                    e.getErrorMessage(),
                    e.getExamSessionId(),
                    e.getRegistrationId(),
                    e.getAttempts(),
                    e.getCreatedAt(),
                    e.getSentAt());
        }
    }

    @GetMapping
    public List<EmailLogDto> list(
            @RequestParam(required = false) EmailLog.Status status,
            @RequestParam(required = false) Long sessionId) {
        return emailLogs.search(status, sessionId, PageRequest.of(0, 200)).stream()
                .map(EmailLogDto::from)
                .toList();
    }

    @PostMapping("/{id}/resend")
    public EmailLogDto resend(@PathVariable Long id) {
        return EmailLogDto.from(mail.resend(id));
    }
}
