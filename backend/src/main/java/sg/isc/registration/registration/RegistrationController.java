package sg.isc.registration.registration;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService service;

    public RegistrationController(RegistrationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationDto register(@Valid @RequestBody RegistrationService.RegisterRequest req) {
        return service.register(req);
    }

    @GetMapping
    public List<RegistrationDto> list(
            @RequestParam(required = false) Registration.Status status,
            @RequestParam(required = false) Long courseId) {
        return service.list(status, courseId);
    }

    @PatchMapping("/{id}/cancel")
    public RegistrationDto cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @PostMapping("/{id}/reregister")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationDto reregister(@PathVariable Long id) {
        return service.reregister(id);
    }
}
