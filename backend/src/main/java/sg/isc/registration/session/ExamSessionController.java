package sg.isc.registration.session;

import static sg.isc.registration.common.ApiPaths.API_V1;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sg.isc.registration.common.PageQuery;
import sg.isc.registration.common.PageResponse;

@RestController
@RequestMapping(API_V1 + "/sessions")
@RequiredArgsConstructor
public class ExamSessionController {

    private final ExamSessionService examSessionService;

    @GetMapping
    public PageResponse<ExamSessionResponse> list(
            @RequestParam(required = false) ExamSession.Status status,
            @RequestParam(required = false) Long courseId,
            @RequestParam(defaultValue = "false") boolean openOnly,
            @Valid @ModelAttribute PageQuery pageQuery) {
        return examSessionService.list(status, courseId, openOnly, pageQuery);
    }

    @GetMapping("/{examSessionId}")
    public ExamSessionDetailResponse detail(@PathVariable Long examSessionId) {
        return examSessionService.detail(examSessionId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamSessionDetailResponse create(@Valid @RequestBody ExamSessionCreateRequest request) {
        return examSessionService.create(request);
    }

    @PutMapping("/{examSessionId}")
    public ExamSessionDetailResponse update(
            @PathVariable Long examSessionId, @Valid @RequestBody ExamSessionFieldsRequest request) {
        return examSessionService.update(examSessionId, request);
    }

    @PostMapping("/{examSessionId}/registrations")
    public ExamSessionDetailResponse addRegistrations(
            @PathVariable Long examSessionId, @Valid @RequestBody ExamSessionRegistrationsRequest request) {
        return examSessionService.addRegistrations(examSessionId, request.registrationIds());
    }

    @DeleteMapping("/{examSessionId}/registrations/{registrationId}")
    public ExamSessionDetailResponse removeRegistration(
            @PathVariable Long examSessionId, @PathVariable Long registrationId) {
        return examSessionService.removeRegistration(examSessionId, registrationId);
    }

    @PostMapping("/{examSessionId}/notify")
    public ExamSessionDetailResponse notifyParticipants(@PathVariable Long examSessionId) {
        return examSessionService.notifyParticipants(examSessionId);
    }

    @PutMapping("/{examSessionId}/results")
    public ExamSessionDetailResponse recordResults(
            @PathVariable Long examSessionId, @Valid @RequestBody ExamSessionResultsRequest request) {
        return examSessionService.recordResults(examSessionId, request.results());
    }

    @PostMapping("/{examSessionId}/release")
    public ExamSessionDetailResponse release(@PathVariable Long examSessionId) {
        return examSessionService.release(examSessionId);
    }
}
