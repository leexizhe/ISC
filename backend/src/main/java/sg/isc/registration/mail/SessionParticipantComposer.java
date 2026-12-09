package sg.isc.registration.mail;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;
import sg.isc.registration.participant.Participant;

/** Tells a participant when and where to sit the exam. */
@Component("SESSION_PARTICIPANT")
@RequiredArgsConstructor
public class SessionParticipantComposer implements EmailComposer {

    private static final long REPORT_MINUTES_BEFORE_START = 30;
    private static final String TEMPLATE = "mail/session-participant";

    private final MailTemplates mailTemplates;

    @Override
    public String recipient(SessionMailData data, SessionMailData.RosterEntry entry) {
        return entry.participant().getEmail();
    }

    @Override
    public EmailMessage compose(SessionMailData data, SessionMailData.RosterEntry entry) {
        Participant participant = entry.participant();
        Context context = mailTemplates.buildSessionContext(data, participant.getFullName());
        context.setVariable(
                "reportTime",
                MailTemplates.TIME_FORMAT.format(
                        data.examSession().getStartTime().minusMinutes(REPORT_MINUTES_BEFORE_START)));
        context.setVariable("idDocument", participant.getResidency().getIdDocument());
        context.setVariable("attemptNo", entry.registration().getAttemptNo());
        String subject = "[ISC] Exam Notification: " + data.course().getName() + " on "
                + MailTemplates.DATE_FORMAT.format(data.examSession().getExamDate());
        return new EmailMessage(subject, mailTemplates.render(TEMPLATE, context), List.of());
    }
}
