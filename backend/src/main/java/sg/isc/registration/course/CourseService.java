package sg.isc.registration.course;

import static sg.isc.registration.common.ErrorCode.COURSE_NOT_FOUND;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;

    @Transactional(readOnly = true)
    public List<CourseResponse> list() {
        return courseRepository.findAllByOrderByCategoryAscCodeAsc().stream()
                .map(CourseResponse::from)
                .toList();
    }

    @Transactional
    public CourseResponse update(Long courseId, CourseUpdateRequest request) {
        int updatedRows = courseRepository.updateFeeAndActive(courseId, request.feeSgd(), request.active());
        if (updatedRows != 1) {
            throw new CourseException("Course not found: " + courseId, COURSE_NOT_FOUND);
        }
        log.info("Course updated courseId={} feeSgd={} active={}", courseId, request.feeSgd(), request.active());
        return CourseResponse.from(getCourse(courseId));
    }

    @Transactional(readOnly = true)
    public Course getCourse(Long courseId) {
        return courseRepository
                .findById(courseId)
                .orElseThrow(() -> new CourseException("Course not found: " + courseId, COURSE_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public Map<Long, Course> getCourses(Collection<Long> courseIds) {
        return courseRepository.findAllById(courseIds).stream()
                .collect(Collectors.toMap(Course::getId, Function.identity()));
    }
}
