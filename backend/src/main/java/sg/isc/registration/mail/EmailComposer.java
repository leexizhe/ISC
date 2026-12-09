package sg.isc.registration.mail;

/**
 * Builds one type of email. Implementations are beans named after their {@link EmailLog.Type}, so adding a type is a
 * new enum constant plus a new bean. {@code entry} is null for emails not addressed to a participant.
 */
public interface EmailComposer {

    String recipient(SessionMailData data, SessionMailData.RosterEntry entry);

    EmailMessage compose(SessionMailData data, SessionMailData.RosterEntry entry);
}
