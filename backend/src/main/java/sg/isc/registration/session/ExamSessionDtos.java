package sg.isc.registration.session;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import sg.isc.registration.registration.Registration;
import sg.isc.registration.registration.RegistrationDto;

public final class ExamSessionDtos {

    private ExamSessionDtos() {}

    public record SessionFields(
            @NotNull LocalDate examDate,
            @NotNull LocalTime startTime,
            @NotBlank @Size(max = 200) String venue,
            @NotBlank @Size(max = 150) String coordinatorName,
            @NotBlank @Email @Size(max = 150) String coordinatorEmail,
            @Min(1) @Max(40) int capacity) {}

    public record CreateSessionRequest(
            @NotNull Long courseId, @NotNull @Valid SessionFields session, @NotEmpty List<Long> registrationIds) {}

    public record AddRegistrationsRequest(@NotEmpty List<Long> registrationIds) {}

    public record ResultEntry(@NotNull Long registrationId, Registration.Result result, @Size(max = 500) String remarks) {}

    public record RecordResultsRequest(@NotNull List<@Valid ResultEntry> results) {}

    public record SessionDto(
            Long id,
            Long courseId,
            String courseCode,
            String courseName,
            LocalDate examDate,
            LocalTime startTime,
            String venue,
            String coordinatorName,
            String coordinatorEmail,
            int capacity,
            long participantCount,
            ExamSession.Status status,
            LocalDateTime notifiedAt,
            LocalDateTime resultsReleasedAt) {

        public static SessionDto from(ExamSession s, long count) {
            return new SessionDto(
                    s.getId(),
                    s.getCourse().getId(),
                    s.getCourse().getCode(),
                    s.getCourse().getName(),
                    s.getExamDate(),
                    s.getStartTime(),
                    s.getVenue(),
                    s.getCoordinatorName(),
                    s.getCoordinatorEmail(),
                    s.getCapacity(),
                    count,
                    s.getStatus(),
                    s.getNotifiedAt(),
                    s.getResultsReleasedAt());
        }
    }

    public record SessionDetail(SessionDto session, List<RegistrationDto> registrations) {}
}
