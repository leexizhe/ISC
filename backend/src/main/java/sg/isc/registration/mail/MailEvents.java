package sg.isc.registration.mail;

/** Published inside a transaction; mail is sent only after it commits. */
public final class MailEvents {

    private MailEvents() {}

    public record SessionNotificationRequested(Long examSessionId) {}

    public record ResultsReleased(Long examSessionId) {}
}
