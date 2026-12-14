package sg.isc.registration.mail;

import java.util.List;

/** Published inside a transaction; mail is sent only after it commits. */
public final class MailEvents {

    private MailEvents() {}

    public record SessionNotificationRequested(Long examSessionId) {}

    /** Registrations added to a session that was already notified: only they need their notice. */
    public record ParticipantsAddedAfterNotice(Long examSessionId, List<Long> registrationIds) {}

    public record ResultsReleased(Long examSessionId) {}
}
