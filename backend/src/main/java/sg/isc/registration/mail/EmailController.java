package sg.isc.registration.mail;

import static sg.isc.registration.common.ApiPaths.API_V1;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sg.isc.registration.common.PageQuery;
import sg.isc.registration.common.PageResponse;

@RestController
@RequestMapping(API_V1 + "/emails")
@RequiredArgsConstructor
public class EmailController {

    private final EmailService emailService;

    @GetMapping
    public PageResponse<EmailLogResponse> list(
            @RequestParam(required = false) EmailLog.Status status,
            @RequestParam(required = false) Long examSessionId,
            @Valid @ModelAttribute PageQuery pageQuery) {
        return emailService.list(status, examSessionId, pageQuery);
    }

    @PostMapping("/{emailLogId}/resend")
    public EmailLogResponse resend(@PathVariable Long emailLogId) {
        return emailService.resend(emailLogId);
    }
}
