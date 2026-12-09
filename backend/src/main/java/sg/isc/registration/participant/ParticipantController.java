package sg.isc.registration.participant;

import static sg.isc.registration.common.ApiPaths.API_V1;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sg.isc.registration.common.PageQuery;
import sg.isc.registration.common.PageResponse;

@RestController
@RequestMapping(API_V1 + "/participants")
@RequiredArgsConstructor
public class ParticipantController {

    private final ParticipantService participantService;

    @GetMapping
    public PageResponse<ParticipantResponse> search(
            @RequestParam(required = false) String q, @Valid @ModelAttribute PageQuery pageQuery) {
        return participantService.search(q, pageQuery);
    }

    @GetMapping("/lookup")
    public ParticipantResponse lookup(@RequestParam String idNumber) {
        return participantService.lookup(idNumber);
    }

    @GetMapping("/{participantId}")
    public ParticipantDetailResponse detail(@PathVariable Long participantId) {
        return participantService.detail(participantId);
    }
}
