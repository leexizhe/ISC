package sg.isc.registration.course;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {

    List<Course> findAllByOrderByCategoryAscCodeAsc();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Course c SET c.feeSgd = :feeSgd, c.active = :active
            WHERE c.id = :id
            """)
    int updateFeeAndActive(@Param("id") Long id, @Param("feeSgd") BigDecimal feeSgd, @Param("active") Boolean active);
}
