package sg.isc.registration.session;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import sg.isc.registration.registration.Registration;

public record ExamSessionResultsRequest(@NotNull List<@Valid ResultEntry> results) {

    // A null result clears a previously keyed-in one (the draft can be saved incomplete).
    public record ResultEntry(
            @NotNull Long registrationId,
            Registration.Result result,
            @Size(max = 500) String remarks) {}
}
