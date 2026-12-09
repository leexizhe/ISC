package sg.isc.registration.session;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ExamSessionRegistrationsRequest(@NotEmpty List<@NotNull Long> registrationIds) {}
