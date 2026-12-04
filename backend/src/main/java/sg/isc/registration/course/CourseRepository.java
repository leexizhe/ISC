package sg.isc.registration.course;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import sg.isc.registration.common.BusinessException;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findAllByOrderByCategoryAscCodeAsc();

    default Course getOrThrow(Long id) {
        return findById(id).orElseThrow(() -> BusinessException.notFound("Course", id));
    }
}
