package sg.isc.registration.common;

import java.time.Clock;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Timestamps are {@code Instant}s; the clock's zone (Singapore) is used only to work out the local day, e.g. for "the
 * exam date has arrived". Tests replace the clock with a fixed one.
 */
@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "auditingDateTimeProvider")
public class TimeConfig {

    @Bean
    Clock clock(IscProperties props) {
        return Clock.system(props.zone());
    }

    @Bean
    DateTimeProvider auditingDateTimeProvider(Clock clock) {
        return () -> Optional.of(clock.instant());
    }
}
