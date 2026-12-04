package sg.isc.registration.mail;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Sends mail in the background once the triggering transaction has committed. */
@Component
public class MailEventListener {

    private final MailService mail;

    public MailEventListener(MailService mail) {
        this.mail = mail;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSessionNotification(MailEvents.SessionNotificationRequested event) {
        mail.sendSessionNotifications(event.sessionId());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onResultsReleased(MailEvents.ResultsReleased event) {
        mail.sendResults(event.sessionId());
    }
}
