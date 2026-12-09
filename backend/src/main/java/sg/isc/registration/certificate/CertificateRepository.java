package sg.isc.registration.certificate;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    Optional<Certificate> findByRegistrationId(Long registrationId);

    List<Certificate> findByRegistrationIdIn(Collection<Long> registrationIds);

    long countByCertNoStartingWith(String prefix);
}
