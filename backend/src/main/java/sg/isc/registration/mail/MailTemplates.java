package sg.isc.registration.mail;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;
import sg.isc.registration.common.IscProperties;

/** Thymeleaf contexts shared by the composers. Templates receive preformatted strings only. */
@Component
@RequiredArgsConstructor
public class MailTemplates {

    public static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);
    public static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final ITemplateEngine templateEngine;
    private final IscProperties iscProperties;

    public Context buildContext(String recipientName) {
        Context context = new Context(Locale.ENGLISH);
        context.setVariable("recipientName", recipientName);
        context.setVariable("centre", iscProperties.centre());
        return context;
    }

    public Context buildSessionContext(SessionMailData data, String recipientName) {
        Context context = buildContext(recipientName);
        context.setVariable("courseName", data.course().getName());
        context.setVariable("courseCode", data.course().getCode());
        context.setVariable("examDate", DATE_FORMAT.format(data.examSession().getExamDate()));
        context.setVariable("startTime", TIME_FORMAT.format(data.examSession().getStartTime()));
        context.setVariable("venue", data.examSession().getVenue());
        return context;
    }

    public String render(String template, Context context) {
        return templateEngine.process(template, context);
    }
}
