package sg.isc.registration.session;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sg.isc.registration.session.ExamSessionDtos.AddRegistrationsRequest;
import sg.isc.registration.session.ExamSessionDtos.CreateSessionRequest;
import sg.isc.registration.session.ExamSessionDtos.RecordResultsRequest;
import sg.isc.registration.session.ExamSessionDtos.SessionDetail;
import sg.isc.registration.session.ExamSessionDtos.SessionDto;
import sg.isc.registration.session.ExamSessionDtos.SessionFields;

@RestController
@RequestMapping("/api/sessions")
public class ExamSessionController {

    private final ExamSessionService service;

    public ExamSessionController(ExamSessionService service) {
        this.service = service;
    }

    @GetMapping
    public List<SessionDto> list(
            @RequestParam(required = false) ExamSession.Status status,
            @RequestParam(required = false) Long courseId,
            @RequestParam(defaultValue = "false") boolean openOnly) {
        return service.list(status, courseId, openOnly);
    }

    @GetMapping("/{id}")
    public SessionDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionDetail create(@Valid @RequestBody CreateSessionRequest req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    public SessionDetail update(@PathVariable Long id, @Valid @RequestBody SessionFields req) {
        return service.update(id, req);
    }

    @PostMapping("/{id}/registrations")
    public SessionDetail addRegistrations(@PathVariable Long id, @Valid @RequestBody AddRegistrationsRequest req) {
        return service.addRegistrations(id, req.registrationIds());
    }

    @DeleteMapping("/{id}/registrations/{registrationId}")
    public SessionDetail removeRegistration(@PathVariable Long id, @PathVariable Long registrationId) {
        return service.removeRegistration(id, registrationId);
    }

    @PostMapping("/{id}/notify")
    public SessionDetail notifyParticipants(@PathVariable Long id) {
        return service.notifyParticipants(id);
    }

    @PutMapping("/{id}/results")
    public SessionDetail recordResults(@PathVariable Long id, @Valid @RequestBody RecordResultsRequest req) {
        return service.recordResults(id, req.results());
    }

    @PostMapping("/{id}/release")
    public SessionDetail release(@PathVariable Long id) {
        return service.release(id);
    }
}
