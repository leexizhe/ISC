package sg.isc.registration.registration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import sg.isc.registration.participant.ParticipantRequest;

public record RegistrationCreateRequest(
        @NotNull @Valid ParticipantRequest participant,
        @NotNull @Positive Long courseId,
        @Size(max = 500) String remarks) {}
