package sg.isc.registration.participant;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {

    Optional<Participant> findByIdKey(String idKey);

    Optional<Participant> findByNric(String nric);

    List<Participant> findByPassportNoIgnoreCase(String passportNo);

    @Query("""
            select p from Participant p
            where lower(p.fullName) like lower(concat('%', :q, '%'))
               or upper(p.nric) like upper(concat('%', :q, '%'))
               or upper(p.passportNo) like upper(concat('%', :q, '%'))
               or upper(p.fin) like upper(concat('%', :q, '%'))
               or lower(p.email) like lower(concat('%', :q, '%'))
            order by p.fullName
            """)
    List<Participant> search(@Param("q") String q, Pageable pageable);

    List<Participant> findAllByOrderByUpdatedAtDesc(Pageable pageable);
}
