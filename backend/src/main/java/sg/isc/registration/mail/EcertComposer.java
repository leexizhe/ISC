package sg.isc.registration.mail;

import static sg.isc.registration.common.ErrorCode.CERTIFICATE_NOT_FOUND;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;
import sg.isc.registration.certificate.Certificate;
import sg.isc.registration.certificate.CertificatePdfRenderer;
import sg.isc.registration.certificate.CertificateView;

/** Congratulates a candidate who passed and attaches the e-certificate PDF. */
@Component("ECERT")
@RequiredArgsConstructor
public class EcertComposer implements EmailComposer {

    private static final String TEMPLATE = "mail/ecert";

    private final MailTemplates mailTemplates;
    private final CertificatePdfRenderer certificatePdfRenderer;

    @Override
    public String recipient(SessionMailData data, SessionMailData.RosterEntry entry) {
        return entry.participant().getEmail();
    }

    @Override
    public EmailMessage compose(SessionMailData data, SessionMailData.RosterEntry entry) {
        Long registrationId = entry.registration().getId();
        Certificate certificate = data.findCertificate(registrationId)
                .orElseThrow(() ->
                        new EmailException("No certificate for registration " + registrationId, CERTIFICATE_NOT_FOUND));
        Context context = mailTemplates.buildContext(entry.participant().getFullName());
        context.setVariable("courseName", data.course().getName());
        context.setVariable("certNo", certificate.getCertNo());
        context.setVariable("issueDate", MailTemplates.DATE_FORMAT.format(certificate.getIssueDate()));
        context.setVariable(
                "expiryDate",
                certificate.getExpiryDate() == null
                        ? null
                        : MailTemplates.DATE_FORMAT.format(certificate.getExpiryDate()));

        String subject =
                "[ISC] Congratulations - E-Certificate for " + data.course().getName();
        byte[] pdf = certificatePdfRenderer.render(CertificateView.from(
                certificate,
                entry.participant(),
                data.course(),
                data.examSession(),
                data.findPhoto(entry.participant().getId()).orElse(null)));
        EmailMessage.Attachment attachment =
                new EmailMessage.Attachment(certificate.getCertNo() + ".pdf", MediaType.APPLICATION_PDF_VALUE, pdf);
        return new EmailMessage(subject, mailTemplates.render(TEMPLATE, context), List.of(attachment));
    }
}
