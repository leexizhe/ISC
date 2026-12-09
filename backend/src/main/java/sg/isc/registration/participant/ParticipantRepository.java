package sg.isc.registration.participant;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {

    Optional<Participant> findByIdKey(String idKey);

    Optional<Participant> findByNric(String nric);

    List<Participant> findByPassportNoIgnoreCase(String passportNo);

    @Query("""
            SELECT p FROM Participant p
            WHERE (:q IS NULL
                   OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR UPPER(p.nric) LIKE UPPER(CONCAT('%', :q, '%'))
                   OR UPPER(p.passportNo) LIKE UPPER(CONCAT('%', :q, '%'))
                   OR UPPER(p.fin) LIKE UPPER(CONCAT('%', :q, '%'))
                   OR LOWER(p.email) LIKE LOWER(CONCAT('%', :q, '%')))
            """)
    Page<Participant> search(@Param("q") String q, Pageable pageable);
}
