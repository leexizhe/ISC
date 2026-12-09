package sg.isc.registration.mail;

import java.util.List;

/** A composed email, ready to send. */
public record EmailMessage(String subject, String html, List<Attachment> attachments) {

    public record Attachment(String fileName, String contentType, byte[] content) {}
}
