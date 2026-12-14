package sg.isc.registration.mail;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Sends mail in the background once the triggering transaction has committed. */
@Component
@RequiredArgsConstructor
public class MailEventListener {

    private final EmailService emailService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSessionNotificationRequested(MailEvents.SessionNotificationRequested event) {
        emailService.sendSessionNotifications(event.examSessionId());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onParticipantsAddedAfterNotice(MailEvents.ParticipantsAddedAfterNotice event) {
        emailService.sendAddedParticipantNotifications(event.examSessionId(), event.registrationIds());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onResultsReleased(MailEvents.ResultsReleased event) {
        emailService.sendResults(event.examSessionId());
    }
}
