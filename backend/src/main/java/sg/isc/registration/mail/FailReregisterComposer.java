package sg.isc.registration.mail;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;
import sg.isc.registration.registration.Registration;

/** Tells a candidate who failed or was absent to register at the counter for the next exam. */
@Component("FAIL_REREGISTER")
@RequiredArgsConstructor
public class FailReregisterComposer implements EmailComposer {

    private static final String TEMPLATE = "mail/fail-reregister";

    private final MailTemplates mailTemplates;

    @Override
    public String recipient(SessionMailData data, SessionMailData.RosterEntry entry) {
        return entry.participant().getEmail();
    }

    @Override
    public EmailMessage compose(SessionMailData data, SessionMailData.RosterEntry entry) {
        Registration registration = entry.registration();
        Context context = mailTemplates.buildContext(entry.participant().getFullName());
        context.setVariable("courseName", data.course().getName());
        context.setVariable(
                "examDate", MailTemplates.DATE_FORMAT.format(data.examSession().getExamDate()));
        context.setVariable("absent", registration.getStatus() == Registration.Status.ABSENT);
        context.setVariable("assessorRemarks", registration.getAssessorRemarks());
        context.setVariable("idDocument", entry.participant().getResidency().getIdDocument());
        String subject = "[ISC] Assessment Result: " + data.course().getName() + " - Please Register for the Next Exam";
        return new EmailMessage(subject, mailTemplates.render(TEMPLATE, context), List.of());
    }
}
