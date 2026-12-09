package sg.isc.registration.session;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record ExamSessionFieldsRequest(
        @NotNull LocalDate examDate,
        @NotNull LocalTime startTime,
        @NotBlank @Size(max = 200) String venue,
        @NotBlank @Size(max = 150) String coordinatorName,
        @NotBlank @Email @Size(max = 150) String coordinatorEmail,

        @NotNull @Min(1) @Max(ExamSessionFieldsRequest.MAX_CAPACITY)
        Integer capacity) {

    public static final int MAX_CAPACITY = 40;
}
