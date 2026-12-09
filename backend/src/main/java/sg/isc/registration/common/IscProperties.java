package sg.isc.registration.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("isc")
public record IscProperties(
        @NotNull ZoneId zone,
        @Valid @NotNull Admin admin,
        @Valid @NotNull Mail mail,
        @Valid @NotNull Centre centre) {

    public record Admin(
            @NotBlank String username,
            @NotBlank String password,
            @NotBlank String displayName) {}

    public record Mail(@NotBlank String from, @NotBlank String fromName) {}

    public record Centre(
            @NotBlank String name,
            @NotBlank String address,
            String counterHours,
            String counterPhone,
            String counterEmail) {}
}
