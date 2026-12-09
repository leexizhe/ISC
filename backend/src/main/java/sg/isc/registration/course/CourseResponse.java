package sg.isc.registration.course;

import java.math.BigDecimal;

public record CourseResponse(
        Long id,
        String code,
        String name,
        String category,
        Course.Variant variant,
        BigDecimal durationDays,
        BigDecimal feeSgd,
        Integer certValidityYears,
        String targetAudience,
        Boolean active) {

    public static CourseResponse from(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getCode(),
                course.getName(),
                course.getCategory(),
                course.getVariant(),
                course.getDurationDays(),
                course.getFeeSgd(),
                course.getCertValidityYears(),
                course.getTargetAudience(),
                course.getActive());
    }
}
