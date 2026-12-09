package sg.isc.registration.registration;

import static sg.isc.registration.common.ApiPaths.API_V1;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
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
@RequestMapping(API_V1 + "/registrations")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse register(@Valid @RequestBody RegistrationCreateRequest request) {
        return registrationService.register(request);
    }

    @GetMapping
    public List<RegistrationResponse> list(
            @RequestParam(required = false) Registration.Status status, @RequestParam(required = false) Long courseId) {
        return registrationService.list(status, courseId);
    }

    @PatchMapping("/{registrationId}/cancel")
    public RegistrationResponse cancel(@PathVariable Long registrationId) {
        return registrationService.cancel(registrationId);
    }

    @PostMapping("/{registrationId}/reregister")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrationResponse reregister(@PathVariable Long registrationId) {
        return registrationService.reregister(registrationId);
    }
}
