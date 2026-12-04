package sg.isc.registration.participant;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sg.isc.registration.participant.ParticipantDtos.ParticipantDto;
import sg.isc.registration.registration.RegistrationDto;
import sg.isc.registration.registration.RegistrationMapper;
import sg.isc.registration.registration.RegistrationRepository;

@RestController
@RequestMapping("/api/participants")
public class ParticipantController {

    private final ParticipantService service;
    private final RegistrationRepository registrations;
    private final RegistrationMapper mapper;

    public ParticipantController(
            ParticipantService service, RegistrationRepository registrations, RegistrationMapper mapper) {
        this.service = service;
        this.registrations = registrations;
        this.mapper = mapper;
    }

    public record ParticipantDetail(ParticipantDto participant, List<RegistrationDto> registrations) {}

    @GetMapping
    public List<ParticipantDto> search(@RequestParam(required = false) String q) {
        return service.search(q).stream().map(ParticipantDto::from).toList();
    }

    /** Returns 204 when no participant matches, so the counter form simply starts blank. */
    @GetMapping("/lookup")
    public ResponseEntity<ParticipantDto> lookup(@RequestParam String idNumber) {
        return service.lookup(idNumber)
                .map(p -> ResponseEntity.ok(ParticipantDto.from(p)))
                .orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ParticipantDetail detail(@PathVariable Long id) {
        Participant p = service.get(id);
        return new ParticipantDetail(
                ParticipantDto.from(p), mapper.toDtos(registrations.findByParticipantIdOrderByRegisteredAtDesc(id)));
    }
}
