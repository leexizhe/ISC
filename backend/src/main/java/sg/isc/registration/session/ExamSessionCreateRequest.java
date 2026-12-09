package sg.isc.registration.session;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record ExamSessionCreateRequest(
        @NotNull @Positive Long courseId,
        @NotNull @Valid ExamSessionFieldsRequest session,
        @NotEmpty List<@NotNull Long> registrationIds) {

    @AssertTrue(message = "More participants were selected than the session capacity")
    public boolean isCapacitySufficient() {
        return session == null
                || session.capacity() == null
                || registrationIds == null
                || registrationIds.size() <= session.capacity();
    }
}
