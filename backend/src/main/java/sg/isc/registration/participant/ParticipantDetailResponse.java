package sg.isc.registration.participant;

import java.util.List;
import sg.isc.registration.registration.RegistrationResponse;

public record ParticipantDetailResponse(ParticipantResponse participant, List<RegistrationResponse> registrations) {}
