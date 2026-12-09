package sg.isc.registration.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** {@code page}/{@code size} query parameters; each endpoint fixes its own sort order. */
public record PageQuery(
        @Min(0) Integer page,
        @Min(1) @Max(PageQuery.MAX_SIZE) Integer size) {

    public static final int DEFAULT_SIZE = 50;
    public static final int MAX_SIZE = 200;

    public Pageable toPageable(Sort sort) {
        return PageRequest.of(
                Optional.ofNullable(page).orElse(0), Optional.ofNullable(size).orElse(DEFAULT_SIZE), sort);
    }
}
