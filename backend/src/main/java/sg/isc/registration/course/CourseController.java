package sg.isc.registration.course;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseRepository courses;

    public CourseController(CourseRepository courses) {
        this.courses = courses;
    }

    public record CourseDto(
            Long id,
            String code,
            String name,
            String category,
            Course.Variant variant,
            BigDecimal durationDays,
            BigDecimal feeSgd,
            int certValidityYears,
            String targetAudience,
            boolean active) {

        public static CourseDto from(Course c) {
            return new CourseDto(
                    c.getId(),
                    c.getCode(),
                    c.getName(),
                    c.getCategory(),
                    c.getVariant(),
                    c.getDurationDays(),
                    c.getFeeSgd(),
                    c.getCertValidityYears(),
                    c.getTargetAudience(),
                    c.isActive());
        }
    }

    public record UpdateCourseRequest(@NotNull @DecimalMin("0.00") BigDecimal feeSgd, boolean active) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<CourseDto> list() {
        return courses.findAllByOrderByCategoryAscCodeAsc().stream()
                .map(CourseDto::from)
                .toList();
    }

    @PutMapping("/{id}")
    @Transactional
    public CourseDto update(@PathVariable Long id, @Valid @RequestBody UpdateCourseRequest req) {
        Course c = courses.getOrThrow(id);
        c.setFeeSgd(req.feeSgd());
        c.setActive(req.active());
        return CourseDto.from(c);
    }
}
