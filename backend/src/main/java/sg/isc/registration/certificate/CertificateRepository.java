package sg.isc.registration.certificate;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    Optional<Certificate> findByRegistrationId(Long registrationId);

    List<Certificate> findByRegistrationIdIn(Collection<Long> registrationIds);

    @EntityGraph(attributePaths = {"registration", "registration.participant", "registration.course", "registration.examSession"})
    @Query("select c from Certificate c where c.id = :id")
    Optional<Certificate> findForPdf(@Param("id") Long id);

    long countByCertNoStartingWith(String prefix);
}
