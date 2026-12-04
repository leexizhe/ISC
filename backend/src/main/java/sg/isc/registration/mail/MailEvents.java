package sg.isc.registration.mail;

/** Published inside a transaction; mail is sent only after it commits. */
public final class MailEvents {

    private MailEvents() {}

    public record SessionNotificationRequested(Long sessionId) {}

    public record ResultsReleased(Long sessionId) {}
}
