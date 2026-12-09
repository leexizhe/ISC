package sg.isc.registration.mail;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;
import sg.isc.registration.core.CsvFormatter;

/** Sends the exam coordinator the roster, as an HTML table and a CSV attachment. */
@Component("SESSION_COORDINATOR")
@RequiredArgsConstructor
public class SessionCoordinatorComposer implements EmailComposer {

    private static final String TEMPLATE = "mail/session-coordinator";
    private static final String CSV_CONTENT_TYPE = "text/csv";

    private final MailTemplates mailTemplates;

    @Override
    public String recipient(SessionMailData data, SessionMailData.RosterEntry entry) {
        return data.examSession().getCoordinatorEmail();
    }

    @Override
    public EmailMessage compose(SessionMailData data, SessionMailData.RosterEntry entry) {
        List<RosterRow> rows = IntStream.range(0, data.roster().size())
                .mapToObj(index -> RosterRow.from(index + 1, data.roster().get(index)))
                .toList();
        Context context =
                mailTemplates.buildSessionContext(data, data.examSession().getCoordinatorName());
        context.setVariable("capacity", data.examSession().getCapacity());
        context.setVariable("rows", rows);

        String courseCode = data.course().getCode();
        String subject = "[ISC] Candidate Roster: " + courseCode + " on "
                + MailTemplates.DATE_FORMAT.format(data.examSession().getExamDate()) + " (" + rows.size()
                + " candidates)";
        String csv = CsvFormatter.format(
                RosterRow.CSV_HEADER,
                rows.stream().<List<?>>map(RosterRow::toCsvFields).toList());
        EmailMessage.Attachment attachment = new EmailMessage.Attachment(
                "roster-" + courseCode + "-" + data.examSession().getExamDate() + ".csv",
                CSV_CONTENT_TYPE,
                csv.getBytes(StandardCharsets.UTF_8));
        return new EmailMessage(subject, mailTemplates.render(TEMPLATE, context), List.of(attachment));
    }
}
